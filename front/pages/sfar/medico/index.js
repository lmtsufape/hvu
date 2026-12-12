import React from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../src/sfar/shared/components/SfarLayout";
import SfarIcon from "../../../src/sfar/shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
} from "../../../src/sfar/shared/components/SfarUi";
import styles from "../../../src/sfar/shared/components/SfarDashboard.module.css";

function HubMedicoContent({ usuario }) {
  const router = useRouter();

  const novasRequisicoes = [
    {
      title: "Solicitação Geral",
      description: "Requisite medicamentos e materiais para atendimento clínico (retirada em até 4 dias úteis).",
      icon: "clipboardList",
      tone: "primary",
      href: "/sfar/medico/nova-solicitacao",
      soon: false,
      statusLabel: "Ativo",
    },
    {
      title: "Kit Cirúrgico",
      description: "Envie lista personalizada ou modelo básico com 24h de antecedência vinculada à data do procedimento.",
      icon: "kitMedical",
      tone: "purple",
      href: "/sfar/medico/novo-kit",
      soon: false,
      statusLabel: "Ativo",
    },
    {
      title: "Medicamentos Controlados",
      description: "Requisição de itens sujeitos a controle especial e receituário.",
      icon: "shield",
      tone: "info",
      href: "/sfar/medico/controlados",
      soon: false,
      statusLabel: "Ativo",
    },
    {
      title: "Solicitação em Contingência",
      description: "Atendimento imediato em urgência assistencial com regularização em até 48h úteis.",
      icon: "warning",
      tone: "warning",
      href: "/sfar/medico/contingencia",
      soon: false,
      statusLabel: "Ativo",
    },
  ];

  const acompanhamento = [
    {
      title: "Minhas Solicitações",
      description: "Acompanhe o andamento, prazos de retirada, confirmação de recebimento e timeline.",
      icon: "clockRotateLeft",
      tone: "primary",
      href: "/sfar/medico/solicitacoes",
      soon: false,
      statusLabel: "Ativo",
    },
    {
      title: "Registrar Devolução",
      description: "Informe materiais ou sobras de kit cirúrgico para conferência pela farmácia.",
      icon: "rotateLeft",
      tone: "info",
      href: "/sfar/medico/devolucao",
      soon: false,
      statusLabel: "Ativo",
    },
    {
      title: "Central de Notificações",
      description: "Consulte alertas de disponibilização para retirada, prazos e devoluções pendentes.",
      icon: "bell",
      tone: "warning",
      href: "/sfar/medico/notificacoes",
      soon: false,
      statusLabel: "Ativo",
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
              disabled={item.soon}
              className={styles.actionCard}
              onClick={() => !item.soon && item.href && router.push(item.href)}
            >
              <div className={styles.actionCardTop}>
                <span className={`${styles.actionIconWrap} ${iconToneClass(item.tone)}`}>
                  <SfarIcon name={item.icon} size={20} />
                </span>
                {item.soon ? (
                  <StatusBadge tone="neutral" icon="clock">
                    Em desenvolvimento · {item.sliceLabel}
                  </StatusBadge>
                ) : (
                  <StatusBadge tone="success" icon="circleCheck">
                    {item.statusLabel || "Ativo"}
                  </StatusBadge>
                )}
              </div>
              <div>
                <h3 className={styles.actionCardTitle}>{item.title}</h3>
                <p className={styles.actionCardDesc}>{item.description}</p>
              </div>
              {item.soon ? (
                <span className={`${styles.actionCardFooter} ${styles.actionCardFooterMuted}`}>
                  <span>Disponível no próximo ciclo</span>
                </span>
              ) : (
                <span className={styles.actionCardFooter}>
                  <span>Abrir módulo</span>
                  <SfarIcon name="arrowRight" size={13} />
                </span>
              )}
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
              disabled={item.soon}
              className={styles.actionCard}
              onClick={() => !item.soon && item.href && router.push(item.href)}
            >
              <div className={styles.actionCardTop}>
                <span className={`${styles.actionIconWrap} ${iconToneClass(item.tone)}`}>
                  <SfarIcon name={item.icon} size={20} />
                </span>
                {item.soon ? (
                  <StatusBadge tone="neutral" icon="clock">
                    Em desenvolvimento · {item.sliceLabel}
                  </StatusBadge>
                ) : (
                  <StatusBadge tone="success" icon="circleCheck">
                    {item.statusLabel || "Ativo"}
                  </StatusBadge>
                )}
              </div>
              <div>
                <h3 className={styles.actionCardTitle}>{item.title}</h3>
                <p className={styles.actionCardDesc}>{item.description}</p>
              </div>
              {item.soon ? (
                <span className={`${styles.actionCardFooter} ${styles.actionCardFooterMuted}`}>
                  <span>Disponível no próximo ciclo</span>
                </span>
              ) : (
                <span className={styles.actionCardFooter}>
                  <span>Abrir módulo</span>
                  <SfarIcon name="arrowRight" size={13} />
                </span>
              )}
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
