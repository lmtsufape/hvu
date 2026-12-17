import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../src/sfar/shared/components/SfarLayout";
import SfarIcon from "../../../src/sfar/shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  KpiCard,
} from "../../../src/sfar/shared/components/SfarUi";
import PrimeiroAcessoFarmaceuticoCard from "../../../src/sfar/farmaceutico/components/PrimeiroAcessoFarmaceuticoCard";
import { getMeuPerfilFarmaceutico } from "../../../src/sfar/farmaceutico/services/farmaceuticoService";
import { listarProdutos } from "../../../src/sfar/produto/services/produtoService";
import { listarFornecedores } from "../../../src/sfar/fornecedor/services/fornecedorService";
import { buscarIndicadoresEstoque } from "../../../src/sfar/estoque/services/estoqueService";
import { buscarIndicadoresSolicitacoes } from "../../../src/sfar/solicitacao/services/solicitacaoService";
import { buscarResumoExpedienteSfar } from "../../../src/sfar/configuracao/services/configuracaoSfarService";
import ExpedienteStatusBanner from "../../../src/sfar/configuracao/components/ExpedienteStatusBanner";
import styles from "../../../src/sfar/shared/components/SfarDashboard.module.css";

function DashboardFarmaceuticoContent() {
  const router = useRouter();
  const [perfil, setPerfil] = useState(null);
  const [expediente, setExpediente] = useState(null);
  const [precisaPrimeiroAcesso, setPrecisaPrimeiroAcesso] = useState(false);
  const [metricas, setMetricas] = useState({
    produtosAtivos: 0,
    fornecedoresAtivos: 0,
    lotesVencidos: 0,
    lotesVencendo60Dias: 0,
    diasAlertaVencimento: 60,
    produtosAbaixoMinimo: 0,
    totalLotesAtivos: 0,
    solicitacoesPendentes: 0,
    solicitacoesDisponiveisRetirada: 0,
    carregando: true,
  });

  const carregarMetricas = useCallback(async () => {
    const [produtosData, fornecedoresData, estoqueData, solicitacoesData, expedienteData] =
      await Promise.all([
        listarProdutos().catch(() => []),
        listarFornecedores().catch(() => []),
        buscarIndicadoresEstoque().catch(() => null),
        buscarIndicadoresSolicitacoes().catch(() => null),
        buscarResumoExpedienteSfar().catch(() => null),
      ]);
    const produtos = Array.isArray(produtosData) ? produtosData : [];
    const fornecedores = Array.isArray(fornecedoresData) ? fornecedoresData : [];
    if (expedienteData) setExpediente(expedienteData);

    setMetricas({
      produtosAtivos: produtos.filter((p) => p.ativo).length,
      fornecedoresAtivos: fornecedores.filter((f) => f.ativo).length,
      lotesVencidos: estoqueData?.lotesVencidos ?? 0,
      lotesVencendo60Dias: estoqueData?.lotesVencendo60Dias ?? 0,
      diasAlertaVencimento: estoqueData?.diasAlertaVencimento ?? 60,
      produtosAbaixoMinimo: estoqueData?.produtosAbaixoMinimo ?? 0,
      totalLotesAtivos: estoqueData?.totalLotesAtivos ?? 0,
      solicitacoesPendentes: (solicitacoesData?.abertas ?? 0) + (solicitacoesData?.emAnalise ?? 0),
      solicitacoesDisponiveisRetirada: solicitacoesData?.disponiveisRetirada ?? 0,
      carregando: false,
    });
  }, []);

  useEffect(() => {
    let active = true;
    async function loadDashboard() {
      try {
        const perfilData = await getMeuPerfilFarmaceutico();
        if (!active) return;
        setPerfil(perfilData);
        setPrecisaPrimeiroAcesso(false);
        await carregarMetricas();
      } catch (error) {
        if (!active) return;
        if (error?.response?.status === 404) {
          setPrecisaPrimeiroAcesso(true);
          setMetricas((prev) => ({ ...prev, carregando: false }));
          return;
        }
        await carregarMetricas();
      }
    }
    loadDashboard();
    return () => {
      active = false;
    };
  }, [carregarMetricas]);

  if (precisaPrimeiroAcesso) {
    return (
      <PrimeiroAcessoFarmaceuticoCard
        onConcluido={(perfilCriado) => {
          setPerfil(perfilCriado);
          setPrecisaPrimeiroAcesso(false);
          carregarMetricas();
        }}
      />
    );
  }

  const operacoesAtivas = [
    {
      title: "Fila de Solicitações",
      description: "Analise solicitações gerais, controlados, contingências, kits cirúrgicos e conferências de devolução.",
      icon: "clipboardList",
      tone: "purple",
      href: "/sfar/farmaceutico/solicitacoes",
    },
    {
      title: "Registrar Contingência",
      description: "Registre atendimentos já realizados fora do sistema (urgência ou indisponibilidade) com baixa direta de lotes.",
      icon: "warning",
      tone: "warning",
      href: "/sfar/farmaceutico/contingencia",
    },
    {
      title: "Modelos de Kit Cirúrgico",
      description: "Gerencie conjuntos padronizados de kits básicos para seleção rápida pelos médicos.",
      icon: "kitMedical",
      tone: "purple",
      href: "/sfar/farmaceutico/modelos-kit",
    },
    {
      title: "Notas Fiscais & Entrada",
      description: "Registre notas fiscais com anexo PDF e crie lotes rastreáveis no estoque.",
      icon: "fileInvoice",
      tone: "primary",
      href: "/sfar/farmaceutico/notas-entrada",
    },
    {
      title: "Análise de Estoque",
      description: `Monitore lotes, validades em até ${metricas.diasAlertaVencimento} dias, estoque mínimo, inventário e baixas.`,
      icon: "boxes",
      tone: "warning",
      href: "/sfar/farmaceutico/estoque",
    },
    {
      title: "Catálogo de Produtos",
      description: "Cadastre, edite, pesquise e gerencie controle especial, receituário e limites de estoque.",
      icon: "pills",
      tone: "primary",
      href: "/sfar/farmaceutico/produtos",
    },
    {
      title: "Fornecedores",
      description: "Gerencie fornecedores homologados com validação de CNPJ e controle de status.",
      icon: "supplier",
      tone: "info",
      href: "/sfar/farmaceutico/fornecedores",
    },
    {
      title: "Acesso Físico",
      description: "Registre a entrada e saída de terceiros, manutenção e visitantes acompanhados.",
      icon: "shield",
      tone: "info",
      href: "/sfar/farmaceutico/acessos",
    },
    {
      title: "Central de Notificações",
      description: "Acompanhe alertas automáticos de solicitações, validade de lotes e estoque mínimo.",
      icon: "bell",
      tone: "warning",
      href: "/sfar/farmaceutico/notificacoes",
    },
    {
      title: "Relatórios Gerenciais",
      description: "Indicadores de consumo, contingências, movimentações, livro de controlados e exportação em PDF/Excel.",
      icon: "chart",
      tone: "info",
      href: "/sfar/farmaceutico/relatorios",
    },
    {
      title: "Equipe Farmacêutica",
      description: "Cadastre, gerencie ativações/desligamentos e redefina senhas dos farmacêuticos da SFAR.",
      icon: "doctor",
      tone: "purple",
      href: "/sfar/farmaceutico/equipe",
    },
    {
      title: "Médicos Veterinários",
      description: "Consulte médicos cadastrados no HVU, cadastre novos solicitantes e redefina senhas diretamente.",
      icon: "stethoscope",
      tone: "primary",
      href: "/sfar/farmaceutico/medicos",
    },
    {
      title: "Configurações da Farmácia",
      description: "Ajuste horários de expediente, prazos operacionais, feriados/recessos e execute rotinas sob demanda.",
      icon: "gear",
      tone: "info",
      href: "/sfar/farmaceutico/configuracoes",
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
        title="Painel da Farmácia Hospitalar (SFAR)"
        subtitle={
          perfil
            ? `${perfil.nome} · ${perfil.crf}`
            : "Gestão de catálogo, fornecedores, estoque, dispensação e rastreabilidade"
        }
        actions={
          <>
            <SfarButton
              variant="secondary"
              icon="boxes"
              onClick={() => router.push("/sfar/farmaceutico/estoque")}
            >
              Análise de Estoque
            </SfarButton>
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => router.push("/sfar/farmaceutico/notas-entrada/nova")}
            >
              Nova Nota de Entrada
            </SfarButton>
          </>
        }
      />

      <ExpedienteStatusBanner expediente={expediente} showHorarioPadrao={false} />

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
          gap: 16,
          marginBottom: 28,
        }}
      >
        <KpiCard
          label="Solicitações pendentes"
          value={metricas.carregando ? "..." : metricas.solicitacoesPendentes}
          hint={`${metricas.solicitacoesDisponiveisRetirada} pronta(s) para retirada`}
          icon="clipboardList"
          tone="purple"
          onClick={() => router.push("/sfar/farmaceutico/solicitacoes")}
        />
        <KpiCard
          label="Produtos ativos"
          value={metricas.carregando ? "..." : metricas.produtosAtivos}
          hint={`${metricas.totalLotesAtivos} lote(s) com saldo · ${metricas.fornecedoresAtivos} fornecedor(es)`}
          icon="pills"
          tone="primary"
          onClick={() => router.push("/sfar/farmaceutico/produtos")}
        />
        <KpiCard
          label="Lotes vencidos"
          value={metricas.carregando ? "..." : metricas.lotesVencidos}
          hint="Itens expirados para segregação/descarte"
          icon="calendarXmark"
          tone="danger"
          onClick={() => router.push("/sfar/farmaceutico/estoque")}
        />
        <KpiCard
          label={`Vencendo em até ${metricas.diasAlertaVencimento} dias`}
          value={metricas.carregando ? "..." : metricas.lotesVencendo60Dias}
          hint="Lotes com validade próxima"
          icon="clock"
          tone="warning"
          onClick={() => router.push("/sfar/farmaceutico/estoque")}
        />
        <KpiCard
          label="Abaixo do estoque mínimo"
          value={metricas.carregando ? "..." : metricas.produtosAbaixoMinimo}
          hint="Produtos que exigem reposição"
          icon="warning"
          tone="purple"
          onClick={() => router.push("/sfar/farmaceutico/estoque")}
        />
      </div>

      <section className={styles.sectionBlock}>
        <div className={styles.sectionHeader}>
          <h2 className={styles.sectionTitle}>Módulos Disponíveis</h2>
        </div>
        <div className={styles.actionGrid}>
          {operacoesAtivas.map((item) => (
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

export default function SfarFarmaceuticoDashboardPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <DashboardFarmaceuticoContent />
    </SfarLayout>
  );
}
