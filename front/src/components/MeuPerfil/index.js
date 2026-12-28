import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import { Slide, ToastContainer } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  faArrowLeft,
  faBuilding,
  faCity,
  faEnvelope,
  faHashtag,
  faIdCard,
  faKey,
  faLocationDot,
  faLock,
  faMapPin,
  faPenToSquare,
  faPhone,
  faPrescriptionBottleMedical,
  faRoad,
  faShieldHalved,
  faSpinner,
  faStethoscope,
  faTriangleExclamation,
  faUser,
  faUserTag,
} from "@fortawesome/free-solid-svg-icons";
import styles from "./index.module.css";
import { getUsuarioById } from "../../../services/userService";
import { getMeuPerfilFarmaceutico } from "../../sfar/farmaceutico/services/farmaceuticoService";
import { consultarEscopoContaSfar } from "../../sfar/medico/services/medicoSfarService";
import AlterarMinhaSenhaModal from "../../sfar/shared/components/AlterarMinhaSenhaModal";

function getInitials(nome) {
  if (!nome || typeof nome !== "string") return "U";
  const parts = nome.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "U";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function resolveRoleLabel(roles = [], somenteFarmacia = false) {
  const normalized = (Array.isArray(roles) ? roles : []).map((r) =>
    String(r || "").toLowerCase()
  );
  if (normalized.includes("farmaceutico")) return "Farmacêutico(a)";
  if (normalized.includes("secretario")) return "Secretário(a)";
  if (normalized.includes("medico")) {
    return somenteFarmacia ? "Solicitante SFAR" : "Médico(a) Veterinário(a)";
  }
  if (normalized.includes("patologista")) return "Patologista · LAPA";
  if (normalized.includes("admin_lapa")) return "Administrador · LAPA";
  if (normalized.includes("tutor")) return "Tutor";
  return "Usuário HVU";
}

function hasValidAddress(endereco) {
  if (!endereco || typeof endereco !== "object") return false;
  const temNumero =
    endereco.numero !== null &&
    endereco.numero !== undefined &&
    String(endereco.numero).trim() !== "";
  return Boolean(
    endereco.rua ||
      endereco.bairro ||
      temNumero ||
      endereco.cep ||
      endereco.cidade ||
      endereco.estado
  );
}

function MeuPerfilList() {
  const router = useRouter();
  const { id } = router.query;
  const [usuario, setUsuario] = useState(null);
  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState("");
  const [authChecked, setAuthChecked] = useState(false);
  const [loading, setLoading] = useState(true);
  const [erro, setErro] = useState("");
  const [crf, setCrf] = useState("");
  const [somenteFarmacia, setSomenteFarmacia] = useState(false);
  const [senhaModalOpen, setSenhaModalOpen] = useState(false);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const storedToken = localStorage.getItem("token") || "";
      let storedRoles = [];
      try {
        const parsed = JSON.parse(localStorage.getItem("roles") || "[]");
        if (Array.isArray(parsed)) storedRoles = parsed;
      } catch {
        storedRoles = [];
      }
      setToken(storedToken);
      setRoles(storedRoles);
      setAuthChecked(true);
    }
  }, []);

  const normalizedRoles = useMemo(
    () => roles.map((r) => String(r || "").toLowerCase()),
    [roles]
  );

  const isFarmaceutico = normalizedRoles.includes("farmaceutico");
  const isMedico = normalizedRoles.includes("medico");
  const isLapa =
    normalizedRoles.includes("admin_lapa") ||
    normalizedRoles.includes("patologista");

  useEffect(() => {
    if (!authChecked) return;
    if (!token) {
      setLoading(false);
      return;
    }
    if (!id) return;

    let active = true;
    setLoading(true);
    setErro("");

    const extras = [];
    if (isFarmaceutico) {
      extras.push(
        getMeuPerfilFarmaceutico()
          .then((perfil) => {
            if (active && perfil?.crf) setCrf(perfil.crf);
          })
          .catch(() => {})
      );
    }
    if (isMedico) {
      extras.push(
        consultarEscopoContaSfar()
          .then((escopo) => {
            if (active) setSomenteFarmacia(Boolean(escopo?.somenteFarmacia));
          })
          .catch(() => {})
      );
    }

    Promise.all([getUsuarioById(id), ...extras])
      .then(([usuarioData]) => {
        if (!active) return;
        setUsuario(usuarioData || null);
      })
      .catch((error) => {
        if (!active) return;
        const status = error?.response?.status;
        if (status === 404) {
          setErro("Perfil não encontrado.");
        } else if (status === 403) {
          setErro("Você não tem permissão para visualizar este perfil.");
        } else {
          setErro("Não foi possível carregar as informações do perfil.");
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [authChecked, token, id, isFarmaceutico, isMedico]);

  const handleVoltar = () => {
    if (typeof window !== "undefined" && window.history.length > 1) {
      router.back();
      return;
    }
    if (isFarmaceutico) router.push("/sfar/farmaceutico");
    else if (isMedico) router.push(somenteFarmacia ? "/sfar/medico" : "/mainMedico");
    else if (normalizedRoles.includes("secretario")) router.push("/mainSecretario");
    else if (normalizedRoles.includes("tutor")) router.push("/mainTutor");
    else if (normalizedRoles.includes("patologista")) router.push("/lapa/telaprincipallaudos");
    else if (normalizedRoles.includes("admin_lapa")) router.push("/lapa/homeAdmin");
    else router.push("/");
  };

  const handleEditarClick = () => {
    const targetId = usuario?.id || id;
    if (!targetId) return;
    if (isLapa) {
      router.push(`/lapa/updateMeuPerfil/${targetId}`);
    } else {
      router.push(`/updateMeuPerfil/${targetId}`);
    }
  };

  if (authChecked && !token) {
    return (
      <div className={styles.profilePage}>
        <div className={styles.stateCard}>
          <div className={`${styles.stateIcon} ${styles.stateIconError}`}>
            <FontAwesomeIcon icon={faLock} />
          </div>
          <h2 className={styles.stateTitle}>Sessão não autenticada</h2>
          <p className={styles.stateDesc}>
            Faça login novamente para acessar as informações do seu perfil.
          </p>
          <button
            type="button"
            className={styles.primaryBtn}
            onClick={() => router.push("/")}
          >
            Ir para o login
          </button>
        </div>
      </div>
    );
  }

  if (loading || !authChecked) {
    return (
      <div className={styles.profilePage}>
        <div className={styles.stateCard}>
          <div className={styles.stateIcon}>
            <FontAwesomeIcon icon={faSpinner} spin />
          </div>
          <h2 className={styles.stateTitle}>Carregando perfil...</h2>
          <p className={styles.stateDesc}>
            Aguarde enquanto buscamos os dados cadastrais da sua conta.
          </p>
        </div>
      </div>
    );
  }

  if (erro || !usuario) {
    return (
      <div className={styles.profilePage}>
        <div className={styles.topBar}>
          <button type="button" className={styles.backButton} onClick={handleVoltar}>
            <FontAwesomeIcon icon={faArrowLeft} />
            <span>Voltar</span>
          </button>
        </div>
        <div className={styles.stateCard}>
          <div className={`${styles.stateIcon} ${styles.stateIconError}`}>
            <FontAwesomeIcon icon={faTriangleExclamation} />
          </div>
          <h2 className={styles.stateTitle}>Acesso indisponível</h2>
          <p className={styles.stateDesc}>
            {erro || "Não foi possível carregar os dados deste perfil."}
          </p>
        </div>
      </div>
    );
  }

  const roleLabel = resolveRoleLabel(roles, somenteFarmacia);
  const enderecoPreenchido = hasValidAddress(usuario.endereco);

  return (
    <div className={styles.profilePage}>
      <div className={styles.topBar}>
        <button type="button" className={styles.backButton} onClick={handleVoltar}>
          <FontAwesomeIcon icon={faArrowLeft} />
          <span>Voltar</span>
        </button>
      </div>

      <section className={styles.heroCard} aria-label="Resumo do perfil">
        <div className={styles.heroIdentity}>
          <div className={styles.avatarCircle} aria-hidden="true">
            {getInitials(usuario.nome)}
          </div>
          <div className={styles.heroMeta}>
            <h1 className={styles.heroName}>{usuario.nome || "Meu Perfil"}</h1>
            {usuario.email && <span className={styles.heroEmail}>{usuario.email}</span>}
            <div className={styles.badgesRow}>
              <span className={styles.roleBadge}>
                <FontAwesomeIcon icon={faUserTag} />
                <span>{roleLabel}</span>
              </span>
              {isFarmaceutico && crf && (
                <span className={styles.infoBadge}>
                  <FontAwesomeIcon icon={faPrescriptionBottleMedical} />
                  <span>{crf}</span>
                </span>
              )}
              {isMedico && (
                <span className={somenteFarmacia ? styles.scopeBadge : styles.infoBadge}>
                  <FontAwesomeIcon
                    icon={somenteFarmacia ? faPrescriptionBottleMedical : faStethoscope}
                  />
                  <span>
                    {somenteFarmacia ? "Somente Farmácia (SFAR)" : "HVU Completo + Farmácia"}
                  </span>
                </span>
              )}
            </div>
          </div>
        </div>

        <div className={styles.heroActions}>
          {(isFarmaceutico || isMedico) && (
            <button
              type="button"
              className={styles.secondaryBtn}
              onClick={() => setSenhaModalOpen(true)}
            >
              <FontAwesomeIcon icon={faKey} />
              <span>Alterar senha</span>
            </button>
          )}
          <button
            type="button"
            className={styles.primaryBtn}
            onClick={handleEditarClick}
          >
            <FontAwesomeIcon icon={faPenToSquare} />
            <span>Editar perfil</span>
          </button>
        </div>
      </section>

      <div className={styles.sectionsStack}>
        <section className={styles.sectionCard} aria-label="Dados pessoais e contato">
          <div className={styles.sectionHeader}>
            <span className={styles.sectionIcon} aria-hidden="true">
              <FontAwesomeIcon icon={faUser} />
            </span>
            <h2 className={styles.sectionTitle}>Dados Pessoais e Contato</h2>
          </div>
          <div className={styles.sectionBody}>
            <div className={styles.fieldsGrid}>
              <div className={styles.fieldItem}>
                <span className={styles.fieldLabel}>
                  <FontAwesomeIcon icon={faUser} />
                  <span>Nome completo</span>
                </span>
                <span className={usuario.nome ? styles.fieldValue : styles.fieldValueMuted}>
                  {usuario.nome || "Não informado"}
                </span>
              </div>

              <div className={styles.fieldItem}>
                <span className={styles.fieldLabel}>
                  <FontAwesomeIcon icon={faEnvelope} />
                  <span>E-mail</span>
                </span>
                <span className={usuario.email ? styles.fieldValue : styles.fieldValueMuted}>
                  {usuario.email || "Não informado"}
                </span>
              </div>

              <div className={styles.fieldItem}>
                <span className={styles.fieldLabel}>
                  <FontAwesomeIcon icon={faIdCard} />
                  <span>CPF</span>
                </span>
                <span className={usuario.cpf ? styles.fieldValue : styles.fieldValueMuted}>
                  {usuario.cpf || "Não informado"}
                </span>
              </div>

              <div className={styles.fieldItem}>
                <span className={styles.fieldLabel}>
                  <FontAwesomeIcon icon={faPhone} />
                  <span>Telefone</span>
                </span>
                <span className={usuario.telefone ? styles.fieldValue : styles.fieldValueMuted}>
                  {usuario.telefone || "Não informado"}
                </span>
              </div>

              {isFarmaceutico && crf && (
                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faPrescriptionBottleMedical} />
                    <span>Registro Profissional (CRF)</span>
                  </span>
                  <span className={styles.fieldValue}>{crf}</span>
                </div>
              )}

              {isMedico && (
                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faShieldHalved} />
                    <span>Escopo de acesso</span>
                  </span>
                  <span className={styles.fieldValue}>
                    {somenteFarmacia ? "Somente Farmácia (SFAR)" : "HVU Completo + Farmácia"}
                  </span>
                </div>
              )}
            </div>
          </div>
        </section>

        <section className={styles.sectionCard} aria-label="Endereço">
          <div className={styles.sectionHeader}>
            <span className={styles.sectionIcon} aria-hidden="true">
              <FontAwesomeIcon icon={faLocationDot} />
            </span>
            <h2 className={styles.sectionTitle}>Endereço</h2>
          </div>
          <div className={styles.sectionBody}>
            {enderecoPreenchido ? (
              <div className={styles.fieldsGrid}>
                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faRoad} />
                    <span>Rua</span>
                  </span>
                  <span
                    className={
                      usuario.endereco?.rua ? styles.fieldValue : styles.fieldValueMuted
                    }
                  >
                    {usuario.endereco?.rua || "Não informado"}
                  </span>
                </div>

                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faHashtag} />
                    <span>Número</span>
                  </span>
                  {(() => {
                    const numeroVal = usuario.endereco?.numero;
                    const temNumero =
                      numeroVal !== null &&
                      numeroVal !== undefined &&
                      String(numeroVal).trim() !== "";
                    const numeroExibido = temNumero
                      ? String(numeroVal).trim() === "0"
                        ? "S/N"
                        : String(numeroVal)
                      : "Não informado";
                    return (
                      <span
                        className={
                          temNumero ? styles.fieldValue : styles.fieldValueMuted
                        }
                      >
                        {numeroExibido}
                      </span>
                    );
                  })()}
                </div>

                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faBuilding} />
                    <span>Bairro</span>
                  </span>
                  <span
                    className={
                      usuario.endereco?.bairro ? styles.fieldValue : styles.fieldValueMuted
                    }
                  >
                    {usuario.endereco?.bairro || "Não informado"}
                  </span>
                </div>

                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faMapPin} />
                    <span>CEP</span>
                  </span>
                  <span
                    className={
                      usuario.endereco?.cep ? styles.fieldValue : styles.fieldValueMuted
                    }
                  >
                    {usuario.endereco?.cep || "Não informado"}
                  </span>
                </div>

                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faCity} />
                    <span>Cidade</span>
                  </span>
                  <span
                    className={
                      usuario.endereco?.cidade ? styles.fieldValue : styles.fieldValueMuted
                    }
                  >
                    {usuario.endereco?.cidade || "Não informado"}
                  </span>
                </div>

                <div className={styles.fieldItem}>
                  <span className={styles.fieldLabel}>
                    <FontAwesomeIcon icon={faLocationDot} />
                    <span>Estado</span>
                  </span>
                  <span
                    className={
                      usuario.endereco?.estado ? styles.fieldValue : styles.fieldValueMuted
                    }
                  >
                    {usuario.endereco?.estado || "Não informado"}
                  </span>
                </div>
              </div>
            ) : (
              <div className={styles.emptyAddressBox}>
                <span>Nenhum endereço cadastrado para este perfil.</span>
                <button
                  type="button"
                  className={styles.secondaryBtn}
                  onClick={handleEditarClick}
                >
                  <FontAwesomeIcon icon={faPenToSquare} />
                  <span>Adicionar endereço</span>
                </button>
              </div>
            )}
          </div>
        </section>
      </div>

      {(isFarmaceutico || isMedico) && (
        <AlterarMinhaSenhaModal
          open={senhaModalOpen}
          onClose={() => setSenhaModalOpen(false)}
        />
      )}

      <ToastContainer
        position="bottom-right"
        style={{ maxWidth: "min(360px, calc(100vw - 32px))" }}
        autoClose={4000}
        hideProgressBar={false}
        newestOnTop
        closeOnClick
        pauseOnHover
        transition={Slide}
      />
    </div>
  );
}

export default MeuPerfilList;
