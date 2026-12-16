import React, { useEffect, useState } from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../src/sfar/shared/components/SfarLayout";
import SfarIcon from "../../../src/sfar/shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
} from "../../../src/sfar/shared/components/SfarUi";
import { consultarRestricoesMedico } from "../../../src/sfar/solicitacao/services/solicitacaoService";
import { consultarEscopoContaSfar } from "../../../src/sfar/medico/services/medicoSfarService";
import { buscarResumoExpedienteSfar } from "../../../src/sfar/configuracao/services/configuracaoSfarService";
import { formatHoraPtBr } from "../../../src/sfar/configuracao/utils/configuracaoSfarUtils";
import styles from "../../../src/sfar/shared/components/SfarDashboard.module.css";

function HubMedicoContent({ usuario }) {
  const router = useRouter();
  const [restricoes, setRestricoes] = useState(null);
  const [expediente, setExpediente] = useState(null);
  const [somenteFarmacia, setSomenteFarmacia] = useState(() => {
    if (typeof window === "undefined") return false;
    try {
      return window.localStorage.getItem("sfar_somente_farmacia") === "true";
    } catch {
      return false;
    }
  });

  useEffect(() => {
    let active = true;
    Promise.all([
      consultarRestricoesMedico().catch(() => null),
      buscarResumoExpedienteSfar().catch(() => null),
      consultarEscopoContaSfar().catch(() => null),
    ]).then(([restricoesData, expedienteData, escopoData]) => {
      if (!active) return;
      if (restricoesData) setRestricoes(restricoesData);
      if (expedienteData) setExpediente(expedienteData);
      if (escopoData && typeof escopoData.somenteFarmacia === "boolean") {
        setSomenteFarmacia(escopoData.somenteFarmacia);
        try {
          window.localStorage.setItem(
            "sfar_somente_farmacia",
            String(escopoData.somenteFarmacia)
          );
        } catch {
          // Ignora erro de storage
        }
      }
    });
    return () => {
      active = false;
    };
  }, []);

  const inicioManha = formatHoraPtBr(expediente?.inicioManha, "07h30");
  const fimManha = formatHoraPtBr(expediente?.fimManha, "12h00");
  const inicioTarde = formatHoraPtBr(expediente?.inicioTarde, "13h00");
  const fimTarde = formatHoraPtBr(expediente?.fimTarde, "16h30");
  const diasRetirada = expediente?.diasUteisRetirada ?? 4;
  const horasContingencia = expediente?.horasUteisContingencia ?? 48;
  const horasKit = expediente?.horasAntecedenciaKit ?? 24;

  const novasRequisicoes = [
    {
      title: "Solicitação Geral",
      description: `Requisite medicamentos e materiais para atendimento clínico (retirada em até ${diasRetirada} dias úteis).`,
      icon: "clipboardList",
      tone: "primary",
      href: "/sfar/medico/nova-solicitacao",
      suspenso: false,
    },
    {
      title: "Kit Cirúrgico",
      description: `Envie lista personalizada ou modelo básico com ${horasKit}h de antecedência vinculada à data do procedimento.`,
      icon: "kitMedical",
      tone: "purple",
      href: "/sfar/medico/novo-kit",
      suspenso: Boolean(restricoes?.suspensoKitCirurgico),
    },
    {
      title: "Medicamentos Controlados",
      description: "Requisição de itens sujeitos a controle especial e receituário.",
      icon: "shield",
      tone: "info",
      href: "/sfar/medico/controlados",
      suspenso: false,
    },
    {
      title: "Solicitação em Contingência",
      description: `Atendimento imediato em urgência assistencial com regularização em até ${horasContingencia}h úteis.`,
      icon: "warning",
      tone: "warning",
      href: "/sfar/medico/contingencia",
      suspenso: Boolean(restricoes?.suspensoContingencia),
    },
  ];

  const acompanhamento = [
    {
      title: "Minhas Solicitações",
      description: "Acompanhe o andamento, prazos de retirada, confirmação de recebimento e timeline.",
      icon: "clockRotateLeft",
      tone: "primary",
      href: "/sfar/medico/solicitacoes",
    },
    {
      title: "Registrar Devolução",
      description: "Informe materiais ou sobras de kit cirúrgico para conferência pela farmácia.",
      icon: "rotateLeft",
      tone: "info",
      href: "/sfar/medico/devolucao",
    },
    {
      title: "Central de Notificações",
      description: "Consulte alertas de disponibilização para retirada, prazos e devoluções pendentes.",
      icon: "bell",
      tone: "warning",
      href: "/sfar/medico/notificacoes",
    },
  ];

  const iconToneClass = (tone) => {
    if (tone === "warning") return styles.actionIconWrapWarning;
    if (tone === "purple") return styles.actionIconWrapPurple;
    if (tone === "info") return styles.actionIconWrapInfo;
    return "";
  };

  return (
    <>
      <PageHeader
        icon="pharmacy"
        title="Farmácia Hospitalar (SFAR)"
        subtitle={
          usuario?.nome
            ? somenteFarmacia
              ? `Painel de Solicitações · ${usuario.nome}`
              : `Painel do Médico · Dr(a). ${usuario.nome}`
            : "Painel de Solicitações — Requisições, kits cirúrgicos, controlados e devoluções"
        }
        actions={
          !somenteFarmacia ? (
            <SfarButton
              variant="secondary"
              icon="arrowLeft"
              onClick={() => router.push("/mainMedico")}
            >
              Voltar ao HVU
            </SfarButton>
          ) : null
        }
      />

      <div className={styles.bannerInfo}>
        <SfarIcon name="circleInfo" size={18} />
        <span>
          <strong>Expediente da Farmácia:</strong> segunda a sexta-feira, das {inicioManha} às {fimManha} e das {inicioTarde} às {fimTarde}.
          Solicitações fora do expediente são encaminhadas para o próximo dia útil, salvo urgência justificada.
        </span>
      </div>

      <section className={styles.sectionBlock}>
        <div className={styles.sectionHeader}>
          <h2 className={styles.sectionTitle}>Nova Requisição</h2>
        </div>
        <div className={styles.actionGrid}>
          {novasRequisicoes.map((item) => (
            <button
              key={item.title}
              type="button"
              className={styles.actionCard}
              onClick={() => router.push(item.href)}
            >
              <div className={styles.actionCardTop}>
                <span className={`${styles.actionIconWrap} ${iconToneClass(item.tone)}`}>
                  <SfarIcon name={item.icon} size={20} />
                </span>
                {item.suspenso && (
                  <StatusBadge tone="danger" icon="ban">
                    Suspenso
                  </StatusBadge>
                )}
              </div>
              <div>
                <h3 className={styles.actionCardTitle}>{item.title}</h3>
                <p className={styles.actionCardDesc}>{item.description}</p>
              </div>
              <span className={styles.actionCardFooter}>
                <span>Abrir módulo</span>
                <SfarIcon name="arrowRight" size={13} />
              </span>
            </button>
          ))}
        </div>
      </section>

      <section className={styles.sectionBlock}>
        <div className={styles.sectionHeader}>
          <h2 className={styles.sectionTitle}>Acompanhamento</h2>
        </div>
        <div className={styles.actionGrid}>
          {acompanhamento.map((item) => (
            <button
              key={item.title}
              type="button"
              className={styles.actionCard}
              onClick={() => router.push(item.href)}
            >
              <div className={styles.actionCardTop}>
                <span className={`${styles.actionIconWrap} ${iconToneClass(item.tone)}`}>
                  <SfarIcon name={item.icon} size={20} />
                </span>
              </div>
              <div>
                <h3 className={styles.actionCardTitle}>{item.title}</h3>
                <p className={styles.actionCardDesc}>{item.description}</p>
              </div>
              <span className={styles.actionCardFooter}>
                <span>Abrir módulo</span>
                <SfarIcon name="arrowRight" size={13} />
              </span>
            </button>
          ))}
        </div>
      </section>
    </>
  );
}

export default function SfarMedicoHubPage() {
  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      {({ usuario }) => <HubMedicoContent usuario={usuario} />}
    </SfarLayout>
  );
}
