import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  faBars,
  faBell,
  faBoxesStacked,
  faBriefcaseMedical,
  faBullhorn,
  faCalendarCheck,
  faChartColumn,
  faChevronLeft,
  faChevronRight,
  faClipboardList,
  faClockRotateLeft,
  faFileInvoice,
  faFolderOpen,
  faGear,
  faHouse,
  faKitMedical,
  faLayerGroup,
  faPaw,
  faPills,
  faPrescriptionBottleMedical,
  faRightFromBracket,
  faRotateLeft,
  faShieldHalved,
  faStethoscope,
  faTags,
  faTriangleExclamation,
  faTruckField,
  faUser,
  faUserDoctor,
  faXmark,
} from "@fortawesome/free-solid-svg-icons";
import { getCurrentUsuario } from "../../../services/userService";
import { consultarEscopoContaSfar } from "../../sfar/medico/services/medicoSfarService";
import { logout } from "../../../common/logout";
import styles from "./index.module.css";

const STORAGE_COLLAPSED_KEY = "hvu_sidebar_collapsed";
const STORAGE_SOMENTE_FARMACIA_KEY = "sfar_somente_farmacia";
const EXPANDED_WIDTH = "260px";
const COLLAPSED_WIDTH = "72px";

// Cache leve em memória para evitar flicker/refetch a cada troca de página enquanto o token for o mesmo
let cachedSession = {
  token: null,
  usuario: null,
  roles: [],
  somenteFarmacia: null,
};

function getInitials(nome) {
  if (!nome || typeof nome !== "string") return "U";
  const parts = nome.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "U";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function resolvePrimaryRole(roles = [], forcedRole = null, variant = "hvu") {
  if (forcedRole) return forcedRole;
  const normalized = (Array.isArray(roles) ? roles : []).map((r) =>
    String(r || "").toLowerCase()
  );

  if (variant === "lapa") {
    if (normalized.includes("patologista")) return "patologista";
    if (normalized.includes("admin_lapa")) return "admin_lapa";
  }

  if (normalized.includes("farmaceutico")) return "farmaceutico";
  if (normalized.includes("secretario")) return "secretario";
  if (normalized.includes("medico")) return "medico";
  if (normalized.includes("tutor")) return "tutor";
  if (normalized.includes("patologista")) return "patologista";
  if (normalized.includes("admin_lapa")) return "admin_lapa";
  return null;
}

function getRoleMeta(role, somenteFarmacia = false) {
  switch (role) {
    case "farmaceutico":
      return { label: "Farmacêutico", moduleTitle: "Farmácia SFAR", homeHref: "/sfar/farmaceutico" };
    case "medico":
      if (somenteFarmacia) {
        return { label: "Solicitante SFAR", moduleTitle: "Farmácia SFAR", homeHref: "/sfar/medico" };
      }
      return { label: "Médico(a)", moduleTitle: "Clínica HVU", homeHref: "/mainMedico" };
    case "secretario":
      return { label: "Secretário(a)", moduleTitle: "Gestão HVU", homeHref: "/mainSecretario" };
    case "tutor":
      return { label: "Tutor", moduleTitle: "Portal do Tutor", homeHref: "/mainTutor" };
    case "patologista":
      return { label: "Patologista", moduleTitle: "Laboratório LAPA", homeHref: "/lapa/telaprincipallaudos" };
    case "admin_lapa":
      return { label: "Admin LAPA", moduleTitle: "Laboratório LAPA", homeHref: "/lapa/homeAdmin" };
    default:
      return { label: "Usuário", moduleTitle: "HVU · UFAPE", homeHref: "/" };
  }
}

function buildNavGroups(role, usuarioId, pathname, somenteFarmacia = false) {
  const inSfar = typeof pathname === "string" && pathname.startsWith("/sfar");

  if (role === "farmaceutico") {
    return [
      {
        title: "Farmácia SFAR",
        items: [
          { label: "Início", href: "/sfar/farmaceutico", icon: faHouse, exact: true },
          { label: "Solicitações", href: "/sfar/farmaceutico/solicitacoes", icon: faClipboardList },
          { label: "Nova Contingência", href: "/sfar/farmaceutico/contingencia", icon: faTriangleExclamation },
          { label: "Modelos de Kit", href: "/sfar/farmaceutico/modelos-kit", icon: faKitMedical },
          { label: "Produtos", href: "/sfar/farmaceutico/produtos", icon: faPills },
          { label: "Fornecedores", href: "/sfar/farmaceutico/fornecedores", icon: faTruckField },
          { label: "Notas de Entrada", href: "/sfar/farmaceutico/notas-entrada", icon: faFileInvoice },
          { label: "Análise de Estoque", href: "/sfar/farmaceutico/estoque", icon: faBoxesStacked },
          { label: "Acesso Físico", href: "/sfar/farmaceutico/acessos", icon: faShieldHalved },
          { label: "Notificações", href: "/sfar/farmaceutico/notificacoes", icon: faBell },
          { label: "Relatórios", href: "/sfar/farmaceutico/relatorios", icon: faChartColumn },
          { label: "Equipe SFAR", href: "/sfar/farmaceutico/equipe", icon: faUserDoctor },
          { label: "Médicos", href: "/sfar/farmaceutico/medicos", icon: faStethoscope },
          { label: "Configurações", href: "/sfar/farmaceutico/configuracoes", icon: faGear },
        ],
      },
    ];
  }

  if (role === "medico") {
    const sfarGroup = {
      title: "Farmácia SFAR",
      items: [
        {
          label: "Painel Farmácia",
          href: "/sfar/medico",
          icon: faPrescriptionBottleMedical,
          exact: true,
        },
        ...(inSfar || somenteFarmacia
          ? [
              { label: "Nova Solicitação", href: "/sfar/medico/nova-solicitacao", icon: faClipboardList },
              { label: "Kits Cirúrgicos", href: "/sfar/medico/novo-kit", icon: faKitMedical },
              { label: "Controlados", href: "/sfar/medico/controlados", icon: faShieldHalved },
              { label: "Contingência", href: "/sfar/medico/contingencia", icon: faTriangleExclamation },
              { label: "Devoluções", href: "/sfar/medico/devolucao", icon: faRotateLeft },
              { label: "Minhas Solicitações", href: "/sfar/medico/solicitacoes", icon: faClockRotateLeft },
              { label: "Notificações", href: "/sfar/medico/notificacoes", icon: faBell },
            ]
          : []),
      ],
    };

    if (somenteFarmacia) {
      return [sfarGroup];
    }

    return [
      {
        title: "Clínica HVU",
        items: [
          { label: "Início", href: "/mainMedico", icon: faHouse, exact: true },
          {
            label: "Agendamentos",
            href: usuarioId ? `/agendamentosByMedico/${usuarioId}` : null,
            icon: faCalendarCheck,
            matchPrefix: "/agendamentosByMedico",
          },
          {
            label: "Pacientes",
            href: usuarioId ? `/pacientesByMedico/${usuarioId}` : null,
            icon: faPaw,
            matchPrefix: "/pacientesByMedico",
          },
        ],
      },
      sfarGroup,
    ];
  }

  if (role === "secretario") {
    return [
      {
        title: "Atendimento",
        items: [
          { label: "Início", href: "/mainSecretario", icon: faHouse, exact: true },
          { label: "Agendamentos", href: "/agendamentosDia", icon: faCalendarCheck },
          { label: "Pacientes", href: "/pacientesBySecretario", icon: faPaw },
          { label: "Veterinários(as)", href: "/getAllMedicos", icon: faUserDoctor },
        ],
      },
      {
        title: "Cadastros",
        items: [
          { label: "Raças", href: "/gerenciarRacas", icon: faTags },
          { label: "Espécies", href: "/gerenciarEspecies", icon: faLayerGroup },
          { label: "Consultas", href: "/gerenciarTiposConsulta", icon: faStethoscope },
          { label: "Especialidades", href: "/gerenciarEspecialidades", icon: faBriefcaseMedical },
          { label: "Avisos", href: "/gerenciarAvisos", icon: faBullhorn },
        ],
      },
    ];
  }

  if (role === "tutor") {
    return [
      {
        title: "Portal do Tutor",
        items: [
          { label: "Início", href: "/mainTutor", icon: faHouse, exact: true },
          { label: "Agendamentos", href: "/meusAgendamentos", icon: faCalendarCheck },
          { label: "Meus Animais", href: "/meusAnimais", icon: faPaw },
        ],
      },
    ];
  }

  if (role === "patologista") {
    return [
      {
        title: "Laboratório LAPA",
        items: [
          { label: "Início", href: "/lapa/telaprincipallaudos", icon: faHouse, exact: true },
          { label: "Cadastros Gerais", href: "/lapa/cadastrosGerais", icon: faFolderOpen },
        ],
      },
    ];
  }

  if (role === "admin_lapa") {
    return [
      {
        title: "Administração LAPA",
        items: [
          { label: "Início", href: "/lapa/homeAdmin", icon: faHouse, exact: true },
        ],
      },
    ];
  }

  return [];
}

function AppSidebar({ variant = "hvu", forcedRole = null, forcedUsuario = null }) {
  const router = useRouter();
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [roles, setRoles] = useState(() => cachedSession.roles || []);
  const [usuario, setUsuario] = useState(() => forcedUsuario || cachedSession.usuario || null);
  const [somenteFarmacia, setSomenteFarmacia] = useState(() =>
    Boolean(cachedSession.somenteFarmacia)
  );

  // Carrega preferência visual de abrir/fechar no cliente
  useEffect(() => {
    try {
      const saved = window.localStorage.getItem(STORAGE_COLLAPSED_KEY);
      if (saved === "true") {
        setCollapsed(true);
      }
    } catch {
      // Ignora erro de storage
    }
  }, []);

  // Aplica padding-left global no body para a sidebar ocupar 100% da altura da tela
  useEffect(() => {
    const width = collapsed ? COLLAPSED_WIDTH : EXPANDED_WIDTH;
    document.body.classList.add("hvu-has-sidebar");
    document.documentElement.style.setProperty("--hvu-sidebar-width", width);

    return () => {
      window.requestAnimationFrame(() => {
        if (!document.querySelector('[data-hvu-sidebar="true"]')) {
          document.body.classList.remove("hvu-has-sidebar");
          document.documentElement.style.removeProperty("--hvu-sidebar-width");
        }
      });
    };
  }, [collapsed]);

  // Fecha o drawer mobile ao trocar de rota
  useEffect(() => {
    setMobileOpen(false);
  }, [router.asPath]);

  // Sincroniza roles e dados do usuário autenticado
  useEffect(() => {
    if (forcedUsuario) {
      setUsuario(forcedUsuario);
    }

    let active = true;
    const token = typeof window !== "undefined" ? window.localStorage.getItem("token") : null;

    if (!token) {
      cachedSession = { token: null, usuario: null, roles: [], somenteFarmacia: null };
      setSomenteFarmacia(false);
      return;
    }

    // Leitura imediata das roles e do escopo salvos no login para renderização sem atraso
    try {
      const rawRoles = window.localStorage.getItem("roles");
      const parsed = rawRoles ? JSON.parse(rawRoles) : [];
      if (Array.isArray(parsed) && parsed.length > 0) {
        setRoles(parsed);
      }
      const savedSomenteFarmacia = window.localStorage.getItem(STORAGE_SOMENTE_FARMACIA_KEY);
      if (savedSomenteFarmacia === "true" || savedSomenteFarmacia === "false") {
        setSomenteFarmacia(savedSomenteFarmacia === "true");
      }
    } catch {
      // Ignora JSON inválido
    }

    if (cachedSession.token === token && cachedSession.usuario) {
      setUsuario(forcedUsuario || cachedSession.usuario);
      if (cachedSession.roles?.length) {
        setRoles(cachedSession.roles);
      }
      if (cachedSession.somenteFarmacia !== null) {
        setSomenteFarmacia(Boolean(cachedSession.somenteFarmacia));
      }
      return;
    }

    async function loadUser() {
      try {
        const data = await getCurrentUsuario();
        if (!active || !data) return;
        const nextRoles = Array.isArray(data.roles) ? data.roles : [];
        const nextUsuario = data.usuario || null;
        const resolved = resolvePrimaryRole(nextRoles, forcedRole, variant);
        let nextSomenteFarmacia = false;
        if (resolved === "medico") {
          try {
            const escopo = await consultarEscopoContaSfar();
            nextSomenteFarmacia = Boolean(escopo?.somenteFarmacia);
          } catch {
            nextSomenteFarmacia = false;
          }
          try {
            window.localStorage.setItem(
              STORAGE_SOMENTE_FARMACIA_KEY,
              String(nextSomenteFarmacia)
            );
          } catch {
            // Ignora erro de storage
          }
        }
        cachedSession = {
          token,
          usuario: nextUsuario,
          roles: nextRoles,
          somenteFarmacia: nextSomenteFarmacia,
        };
        if (!active) return;
        setRoles(nextRoles);
        setUsuario(forcedUsuario || nextUsuario);
        setSomenteFarmacia(nextSomenteFarmacia);
      } catch {
        // Mantém fallback do localStorage
      }
    }

    loadUser();
    return () => {
      active = false;
    };
  }, [forcedUsuario, forcedRole, variant]);

  const primaryRole = useMemo(
    () => resolvePrimaryRole(roles, forcedRole, variant),
    [roles, forcedRole, variant]
  );

  const roleMeta = useMemo(
    () => getRoleMeta(primaryRole, somenteFarmacia),
    [primaryRole, somenteFarmacia]
  );

  const navGroups = useMemo(
    () => buildNavGroups(primaryRole, usuario?.id, router.pathname, somenteFarmacia),
    [primaryRole, usuario?.id, router.pathname, somenteFarmacia]
  );

  const isCompact = collapsed && !mobileOpen;

  const handleToggleCollapse = () => {
    setCollapsed((prev) => {
      const next = !prev;
      try {
        window.localStorage.setItem(STORAGE_COLLAPSED_KEY, String(next));
      } catch {
        // Ignora erro de storage
      }
      return next;
    });
  };

  const isItemActive = (item) => {
    if (item.matchPrefix && router.pathname.startsWith(item.matchPrefix)) {
      return true;
    }
    if (!item.href) return false;
    if (item.exact) {
      return router.pathname === item.href;
    }
    return router.pathname === item.href || router.pathname.startsWith(`${item.href}/`);
  };

  const handleNavigate = (href) => {
    if (!href) return;
    router.push(href);
    setMobileOpen(false);
  };

  const handleProfileClick = () => {
    if (!usuario?.id) return;
    const isLapa = variant === "lapa" || primaryRole === "patologista" || primaryRole === "admin_lapa";
    handleNavigate(isLapa ? `/lapa/meuPerfil/${usuario.id}` : `/meuPerfil/${usuario.id}`);
  };

  const handleLogoutClick = () => {
    cachedSession = { token: null, usuario: null, roles: [], somenteFarmacia: null };
    try {
      window.localStorage.removeItem(STORAGE_SOMENTE_FARMACIA_KEY);
    } catch {
      // Ignora erro
    }
    if (variant === "lapa" || primaryRole === "patologista" || primaryRole === "admin_lapa") {
      try {
        window.localStorage.removeItem("token");
        window.localStorage.removeItem("roles");
      } catch {
        // Ignora erro
      }
      router.push("/lapa");
      return;
    }
    logout();
  };

  return (
    <>
      {/* Barra compacta visível apenas em telas menores (mobile/tablet) */}
      <div className={styles.mobileTopBar}>
        <button
          type="button"
          className={styles.mobileMenuBtn}
          onClick={() => setMobileOpen(true)}
          aria-label="Abrir menu de navegação"
        >
          <FontAwesomeIcon icon={faBars} className={styles.faIcon} />
        </button>

        <button
          type="button"
          className={styles.mobileBrandBtn}
          onClick={() => handleNavigate(roleMeta.homeHref)}
        >
          <img
            src="/hvu_white_logo.svg"
            alt="Logo HVU"
            className={styles.mobileLogo}
          />
          <span className={styles.mobileBrandText}>HVU · {roleMeta.moduleTitle}</span>
        </button>
      </div>

      {mobileOpen && (
        <div
          className={styles.backdrop}
          onClick={() => setMobileOpen(false)}
          aria-hidden="true"
        />
      )}

      <aside
        data-hvu-sidebar="true"
        className={`${styles.sidebar} ${isCompact ? styles.sidebarCollapsed : ""} ${
          mobileOpen ? styles.sidebarMobileOpen : ""
        }`}
        aria-label="Menu lateral de navegação"
      >
        <div className={styles.sidebarHeader}>
          {!isCompact && (
            <button
              type="button"
              className={styles.brandButton}
              onClick={() => handleNavigate(roleMeta.homeHref)}
              title="Ir para a página inicial"
            >
              <img
                src="/hvu_white_logo.svg"
                alt="Logo HVU"
                className={styles.brandLogo}
              />
              <div className={styles.brandText}>
                <span className={styles.brandTitle}>HVU · UFAPE</span>
                <span className={styles.brandSubtitle}>{roleMeta.moduleTitle}</span>
              </div>
            </button>
          )}

          <button
            type="button"
            className={styles.toggleButton}
            onClick={handleToggleCollapse}
            title={isCompact ? "Abrir menu lateral" : "Fechar menu lateral"}
            aria-label={isCompact ? "Abrir menu lateral" : "Fechar menu lateral"}
            aria-expanded={!isCompact}
          >
            <FontAwesomeIcon
              icon={isCompact ? faChevronRight : faChevronLeft}
              className={styles.faIconSmall}
            />
          </button>

          <button
            type="button"
            className={styles.mobileCloseButton}
            onClick={() => setMobileOpen(false)}
            title="Fechar menu"
            aria-label="Fechar menu"
          >
            <FontAwesomeIcon icon={faXmark} className={styles.faIcon} />
          </button>
        </div>

        <nav className={styles.navBody}>
          {navGroups.map((group) => (
            <div key={group.title} className={styles.navGroup}>
              {!isCompact ? (
                <div className={styles.groupTitle}>{group.title}</div>
              ) : (
                <div className={styles.groupDivider} aria-hidden="true" />
              )}

              <div className={styles.groupItems}>
                {group.items.map((item) => {
                  const active = isItemActive(item);
                  const disabled = Boolean(item.soon || !item.href);
                  const tooltip = item.soon ? `${item.label} (em breve)` : item.label;

                  return (
                    <button
                      key={item.label}
                      type="button"
                      disabled={disabled}
                      title={tooltip}
                      aria-label={tooltip}
                      aria-current={active ? "page" : undefined}
                      className={`${styles.navItem} ${
                        active ? styles.navItemActive : ""
                      } ${disabled ? styles.navItemDisabled : ""}`}
                      onClick={() => handleNavigate(item.href)}
                    >
                      <span className={styles.navIconWrap}>
                        <FontAwesomeIcon icon={item.icon} className={styles.faIcon} />
                      </span>
                      {!isCompact && (
                        <>
                          <span className={styles.navLabel}>{item.label}</span>
                          {item.soon && <span className={styles.soonTag}>Breve</span>}
                        </>
                      )}
                    </button>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>

        <div className={styles.sidebarFooter}>
          {!isCompact && (
            <div className={styles.userCard}>
              <div className={styles.userAvatar} aria-hidden="true">
                {getInitials(usuario?.nome)}
              </div>
              <div className={styles.userInfo}>
                <span className={styles.userName} title={usuario?.nome || roleMeta.label}>
                  {usuario?.nome || roleMeta.label}
                </span>
                <span className={styles.userRole}>{roleMeta.label}</span>
              </div>
            </div>
          )}

          <div className={styles.footerActions}>
            <button
              type="button"
              className={`${styles.footerBtn} ${
                router.pathname.includes("meuPerfil") ? styles.navItemActive : ""
              }`}
              onClick={handleProfileClick}
              disabled={!usuario?.id}
              title={usuario?.nome ? `Meu perfil (${usuario.nome})` : "Meu perfil"}
              aria-label="Meu perfil"
            >
              <span className={styles.navIconWrap}>
                <FontAwesomeIcon icon={faUser} className={styles.faIcon} />
              </span>
              {!isCompact && <span className={styles.navLabel}>Meu perfil</span>}
            </button>

            <button
              type="button"
              className={`${styles.footerBtn} ${styles.logoutBtn}`}
              onClick={handleLogoutClick}
              title="Sair do sistema"
              aria-label="Sair do sistema"
            >
              <span className={styles.navIconWrap}>
                <FontAwesomeIcon icon={faRightFromBracket} className={styles.faIcon} />
              </span>
              {!isCompact && <span className={styles.navLabel}>Sair</span>}
            </button>
          </div>
        </div>
      </aside>
    </>
  );
}

export default AppSidebar;
