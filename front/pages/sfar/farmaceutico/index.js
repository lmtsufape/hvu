import React, { useEffect, useState } from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../src/sfar/shared/components/SfarLayout";
import SfarIcon from "../../../src/sfar/shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  KpiCard,
  StatusBadge,
} from "../../../src/sfar/shared/components/SfarUi";
import { getMeuPerfilFarmaceutico } from "../../../src/sfar/farmaceutico/services/farmaceuticoService";
import { listarProdutos } from "../../../src/sfar/produto/services/produtoService";
import { listarFornecedores } from "../../../src/sfar/fornecedor/services/fornecedorService";
import styles from "../../../src/sfar/shared/components/SfarDashboard.module.css";

function DashboardFarmaceuticoContent() {
  const router = useRouter();
  const [perfil, setPerfil] = useState(null);
  const [metricas, setMetricas] = useState({
    produtosAtivos: 0,
    produtosInativos: 0,
    produtosControlados: 0,
    fornecedoresAtivos: 0,
    carregando: true,
  });

  useEffect(() => {
    let active = true;
    async function loadDashboard() {
      try {
        const [perfilData, produtosData, fornecedoresData] = await Promise.all([
          getMeuPerfilFarmaceutico().catch(() => null),
          listarProdutos().catch(() => []),
          listarFornecedores().catch(() => []),
        ]);
        if (!active) return;

        const produtos = Array.isArray(produtosData) ? produtosData : [];
        const fornecedores = Array.isArray(fornecedoresData) ? fornecedoresData : [];

        setPerfil(perfilData);
        setMetricas({
          produtosAtivos: produtos.filter((p) => p.ativo).length,
          produtosInativos: produtos.filter((p) => !p.ativo).length,
          produtosControlados: produtos.filter((p) => p.controleEspecial && p.ativo).length,
          fornecedoresAtivos: fornecedores.filter((f) => f.ativo).length,
          carregando: false,
        });
      } catch {
        if (active) {
          setMetricas((prev) => ({ ...prev, carregando: false }));
        }
      }
    }
    loadDashboard();
    return () => {
      active = false;
    };
  }, []);

  const operacoesAtivas = [
    {
      title: "Catálogo de Produtos",
      description: "Cadastre, edite, pesquise e gerencie controle especial, receituário e limites de estoque.",
      icon: "pills",
      tone: "primary",
      href: "/sfar/farmaceutico/produtos",
      status: "Ativo",
    },
    {
      title: "Fornecedores",
      description: "Gerencie fornecedores homologados com validação de CNPJ e controle de status.",
      icon: "supplier",
      tone: "info",
      href: "/sfar/farmaceutico/fornecedores",
      status: "Ativo",
    },
    {
      title: "Equipe Farmacêutica",
      description: "Cadastre e gerencie farmacêuticos habilitados com registro no CRF para atuar na SFAR.",
      icon: "doctor",
      tone: "purple",
      href: "/sfar/farmaceutico/equipe",
      status: "Ativo",
    },
  ];

  const proximosModulos = [
    {
      title: "Notas Fiscais & Entrada",
      description: "Registro de notas de entrada com anexo PDF e criação de lotes rastreáveis.",
      icon: "fileInvoice",
      tone: "primary",
      sliceLabel: "Slice 2",
    },
    {
      title: "Análise de Estoque",
      description: "Monitoramento de lotes, validade (60 dias), quarentena e alertas de estoque mínimo.",
      icon: "boxes",
      tone: "warning",
      sliceLabel: "Slice 2",
    },
    {
      title: "Fila de Solicitações",
      description: "Análise, dispensação FEFO, registro de receituário, prorrogação e kits cirúrgicos.",
      icon: "clipboardList",
      tone: "purple",
      sliceLabel: "Slices 3–5",
    },
    {
      title: "Relatórios Gerenciais",
      description: "Indicadores de consumo, contingências, movimentações e exportação em PDF/Excel.",
      icon: "chart",
      tone: "info",
      sliceLabel: "Slice 6",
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
              icon="supplier"
              onClick={() => router.push("/sfar/farmaceutico/fornecedores")}
            >
              Fornecedores
            </SfarButton>
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => router.push("/sfar/farmaceutico/produtos")}
            >
              Gerenciar Produtos
            </SfarButton>
          </>
        }
      />

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
          gap: 16,
          marginBottom: 28,
        }}
      >
        <KpiCard
          label="Produtos ativos"
          value={metricas.carregando ? "..." : metricas.produtosAtivos}
          hint="Itens disponíveis no catálogo"
          icon="pills"
          tone="primary"
          onClick={() => router.push("/sfar/farmaceutico/produtos")}
        />
        <KpiCard
          label="Controle especial"
          value={metricas.carregando ? "..." : metricas.produtosControlados}
          hint="Itens sujeitos a controle especial"
          icon="shield"
          tone="purple"
          onClick={() => router.push("/sfar/farmaceutico/produtos")}
        />
        <KpiCard
          label="Fornecedores ativos"
          value={metricas.carregando ? "..." : metricas.fornecedoresAtivos}
          hint="Parceiros habilitados para entrada"
          icon="supplier"
          tone="info"
          onClick={() => router.push("/sfar/farmaceutico/fornecedores")}
        />
        <KpiCard
          label="Produtos inativos"
          value={metricas.carregando ? "..." : metricas.produtosInativos}
          hint="Mantidos apenas para histórico"
          icon="ban"
          tone="warning"
          onClick={() => router.push("/sfar/farmaceutico/produtos")}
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
                <StatusBadge tone="success" icon="circleCheck">
                  {item.status}
                </StatusBadge>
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
          <h2 className={styles.sectionTitle}>Próximas Entregas do Módulo SFAR</h2>
        </div>
        <div className={styles.actionGrid}>
          {proximosModulos.map((item) => (
            <button
              key={item.title}
              type="button"
              disabled
              className={styles.actionCard}
            >
              <div className={styles.actionCardTop}>
                <span className={`${styles.actionIconWrap} ${iconToneClass(item.tone)}`}>
                  <SfarIcon name={item.icon} size={20} />
                </span>
                <StatusBadge tone="neutral" icon="clock">
                  Em desenvolvimento · {item.sliceLabel}
                </StatusBadge>
              </div>
              <div>
                <h3 className={styles.actionCardTitle}>{item.title}</h3>
                <p className={styles.actionCardDesc}>{item.description}</p>
              </div>
              <span className={`${styles.actionCardFooter} ${styles.actionCardFooterMuted}`}>
                <span>Aguardando implementação</span>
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
