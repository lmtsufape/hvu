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
import styles from "../../../src/sfar/shared/components/SfarDashboard.module.css";

function HubMedicoContent({ usuario }) {
  const router = useRouter();
  const [restricoes, setRestricoes] = useState(null);

  useEffect(() => {
    let active = true;
    consultarRestricoesMedico()
      .then((data) => {
        if (active) setRestricoes(data);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  const novasRequisicoes = [
    {
      title: "Solicitação Geral",
      description: "Requisite medicamentos e materiais para atendimento clínico (retirada em até 4 dias úteis).",
      icon: "clipboardList",
      tone: "primary",
      href: "/sfar/medico/nova-solicitacao",
      suspenso: false,
    },
    {
      title: "Kit Cirúrgico",
      description: "Envie lista personalizada ou modelo básico com 24h de antecedência vinculada à data do procedimento.",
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
      description: "Atendimento imediato em urgência assistencial com regularização em até 48h úteis.",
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
            ? `Painel do Médico · Dr(a). ${usuario.nome}`
            : "Painel do Médico — Requisições, kits cirúrgicos, controlados e devoluções"
        }
        actions={
          <SfarButton
            variant="secondary"
            icon="arrowLeft"
            onClick={() => router.push("/mainMedico")}
          >
            Voltar ao HVU
          </SfarButton>
        }
      />

      <div className={styles.bannerInfo}>
        <SfarIcon name="circleInfo" size={18} />
        <span>
          <strong>Expediente da Farmácia:</strong> segunda a sexta-feira, das 07h30 às 12h00 e das 13h00 às 16h30.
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
