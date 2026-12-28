import React, { useCallback, useEffect, useMemo, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  KpiCard,
  StatusBadge,
  FilterBar,
  DataTable,
  ConfirmModal,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  listarProdutos,
  alterarStatusProduto,
  excluirProduto,
} from "../services/produtoService";
import {
  formatCurrencyBRL,
  formatQuantidadeSfar,
  extractApiErrorMessage,
} from "../utils/produtoUtils";
import ProdutoFormModal from "./ProdutoFormModal";
import EntradaAvulsaModal from "../../estoque/components/EntradaAvulsaModal";

function ProdutosManager() {
  const [produtos, setProdutos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [filtroAtivo, setFiltroAtivo] = useState("");
  const [filtroControlado, setFiltroControlado] = useState("");

  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [avulsaState, setAvulsaState] = useState({ open: false, produtoId: "" });
  const [confirmTarget, setConfirmTarget] = useState(null);
  const [confirmAction, setConfirmAction] = useState(null);
  const [isMutating, setIsMutating] = useState(false);

  const carregarProdutos = useCallback(async () => {
    setLoading(true);
    try {
      const ativoParam = filtroAtivo === "" ? undefined : filtroAtivo === "true";
      const controladoParam =
        filtroControlado === "" ? undefined : filtroControlado === "true";
      const data = await listarProdutos({
        termo,
        ativo: ativoParam,
        controleEspecial: controladoParam,
      });
      setProdutos(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar o catálogo de produtos.")
      );
    } finally {
      setLoading(false);
    }
  }, [termo, filtroAtivo, filtroControlado]);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregarProdutos();
    }, 250);
    return () => clearTimeout(timer);
  }, [carregarProdutos]);

  const resumo = useMemo(() => {
    const ativos = produtos.filter((p) => p.ativo).length;
    const controlados = produtos.filter((p) => p.controleEspecial).length;
    return { total: produtos.length, ativos, controlados };
  }, [produtos]);

  const categoriasExistentes = useMemo(
    () => produtos.map((p) => p.categoria).filter(Boolean),
    [produtos]
  );

  const unidadesExistentes = useMemo(
    () => produtos.map((p) => p.unidadeMedida).filter(Boolean),
    [produtos]
  );

  const abrirNovo = () => {
    setEditingId(null);
    setFormOpen(true);
  };

  const abrirEdicao = (id) => {
    setEditingId(id);
    setFormOpen(true);
  };

  const solicitarToggleStatus = (produto) => {
    setConfirmTarget(produto);
    setConfirmAction("toggle");
  };

  const solicitarExclusao = (produto) => {
    setConfirmTarget(produto);
    setConfirmAction("delete");
  };

  const fecharConfirmacao = () => {
    if (isMutating) return;
    setConfirmTarget(null);
    setConfirmAction(null);
  };

  const executarConfirmacao = async () => {
    if (!confirmTarget || !confirmAction || isMutating) return;
    setIsMutating(true);
    try {
      if (confirmAction === "toggle") {
        const novoStatus = !confirmTarget.ativo;
        await alterarStatusProduto(confirmTarget.id, novoStatus);
        toast.success(
          novoStatus
            ? "Produto ativado com sucesso."
            : "Produto inativado preservando o histórico."
        );
      } else if (confirmAction === "delete") {
        await excluirProduto(confirmTarget.id);
        toast.success("Produto excluído com sucesso.");
      }
      setConfirmTarget(null);
      setConfirmAction(null);
      await carregarProdutos();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          confirmAction === "delete"
            ? "Não foi possível excluir o produto. Verifique se ele possui vínculos."
            : "Não foi possível alterar o status do produto."
        )
      );
    } finally {
      setIsMutating(false);
    }
  };

  const limparFiltros = () => {
    setTermo("");
    setFiltroAtivo("");
    setFiltroControlado("");
  };

  const columns = [
    {
      key: "codigo",
      label: "Código",
      render: (p) => <strong>{p.codigo}</strong>,
    },
    {
      key: "nome",
      label: "Produto",
      render: (p) => (
        <div>
          <div style={{ fontWeight: 600 }}>{p.nome}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>{p.categoria}</div>
        </div>
      ),
    },
    {
      key: "unidadeMedida",
      label: "Unidade",
      render: (p) => (
        <div>
          <div>{p.unidadeMedida}</div>
          {p.fracionavel && p.conteudoPorUnidade && (
            <div style={{ fontSize: 12, color: "var(--sfar-primary)" }}>
              Fracionável ({formatQuantidadeSfar(p.conteudoPorUnidade)}{" "}
              {p.unidadeConteudo || "mL"}/{p.unidadeMedida})
            </div>
          )}
        </div>
      ),
    },
    {
      key: "valorUnitario",
      label: "Valor Ref.",
      render: (p) => formatCurrencyBRL(p.valorUnitario),
    },
    {
      key: "limites",
      label: "Estoque Mín / Máx",
      render: (p) => `${p.estoqueMinimo ?? 0} / ${p.estoqueMaximo ?? "—"}`,
    },
    {
      key: "controle",
      label: "Controle",
      render: (p) => (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          {p.controleEspecial ? (
            <StatusBadge tone="purple" icon="shield">
              Controlado
            </StatusBadge>
          ) : (
            <StatusBadge tone="neutral">Padrão</StatusBadge>
          )}
          {p.exigeReceituario && (
            <StatusBadge tone="warning" icon="filePrescription">
              Receituário
            </StatusBadge>
          )}
        </div>
      ),
    },
    {
      key: "ativo",
      label: "Status",
      render: (p) =>
        p.ativo ? (
          <StatusBadge tone="success" icon="circleCheck">
            Ativo
          </StatusBadge>
        ) : (
          <StatusBadge tone="neutral" icon="ban">
            Inativo
          </StatusBadge>
        ),
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (p) => (
        <div className={ui.actionsCell}>
          {p.ativo && (
            <button
              type="button"
              className={ui.iconBtn}
              title="Registrar entrada avulsa de lote"
              aria-label={`Entrada avulsa para ${p.nome}`}
              onClick={() => setAvulsaState({ open: true, produtoId: String(p.id) })}
            >
              <SfarIcon name="boxes" size={14} />
            </button>
          )}
          <button
            type="button"
            className={ui.iconBtn}
            title="Editar produto"
            onClick={() => abrirEdicao(p.id)}
          >
            <SfarIcon name="edit" size={14} />
          </button>
          <button
            type="button"
            className={ui.iconBtn}
            title={p.ativo ? "Inativar produto" : "Reativar produto"}
            onClick={() => solicitarToggleStatus(p)}
          >
            <SfarIcon name={p.ativo ? "toggleOn" : "toggleOff"} size={15} />
          </button>
          <button
            type="button"
            className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
            title="Excluir produto"
            onClick={() => solicitarExclusao(p)}
          >
            <SfarIcon name="trash" size={14} />
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="pills"
        title="Catálogo de Produtos"
        subtitle="Gerencie medicamentos, materiais hospitalares, itens de controle especial e limites de estoque."
        actions={
          <>
            <SfarButton
              variant="secondary"
              icon="boxes"
              onClick={() => setAvulsaState({ open: true, produtoId: "" })}
            >
              Entrada Avulsa
            </SfarButton>
            <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
              Novo Produto
            </SfarButton>
          </>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Produtos encontrados"
          value={loading ? "..." : resumo.total}
          hint="Conforme filtros aplicados"
          icon="pills"
          tone="primary"
        />
        <KpiCard
          label="Produtos ativos"
          value={loading ? "..." : resumo.ativos}
          hint="Disponíveis para estoque e solicitações"
          icon="circleCheck"
          tone="info"
        />
        <KpiCard
          label="Controle especial"
          value={loading ? "..." : resumo.controlados}
          hint="Exigem rastreabilidade específica"
          icon="shield"
          tone="purple"
        />
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <span className={ui.searchIcon}>
            <SfarIcon name="search" size={15} />
          </span>
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Pesquisar por código, nome, categoria ou descrição..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
          />
        </div>

        <select
          className={ui.selectInput}
          aria-label="Filtrar por status"
          value={filtroAtivo}
          onChange={(e) => setFiltroAtivo(e.target.value)}
        >
          <option value="">Todos os status</option>
          <option value="true">Somente ativos</option>
          <option value="false">Somente inativos</option>
        </select>

        <select
          className={ui.selectInput}
          aria-label="Filtrar por controle especial"
          value={filtroControlado}
          onChange={(e) => setFiltroControlado(e.target.value)}
        >
          <option value="">Todos os tipos</option>
          <option value="true">Controle especial</option>
          <option value="false">Uso comum</option>
        </select>

        {(termo || filtroAtivo || filtroControlado) && (
          <SfarButton variant="ghost" icon="close" onClick={limparFiltros}>
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      <DataTable
        columns={columns}
        data={produtos}
        emptyIcon="pills"
        emptyTitle={loading ? "Carregando catálogo..." : "Nenhum produto encontrado"}
        emptyDescription={
          loading
            ? "Buscando produtos cadastrados na farmácia."
            : "Ajuste os filtros ou cadastre o primeiro produto no catálogo SFAR."
        }
        emptyAction={
          !loading && (
            <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
              Cadastrar produto
            </SfarButton>
          )
        }
        footerText={`Exibindo ${produtos.length} produto(s)`}
      />

      <ProdutoFormModal
        open={formOpen}
        produtoId={editingId}
        categoriasExistentes={categoriasExistentes}
        unidadesExistentes={unidadesExistentes}
        onClose={() => setFormOpen(false)}
        onSaved={carregarProdutos}
      />

      <EntradaAvulsaModal
        open={avulsaState.open}
        initialProdutoId={avulsaState.produtoId}
        onClose={() => setAvulsaState({ open: false, produtoId: "" })}
      />

      <ConfirmModal
        open={Boolean(confirmTarget)}
        title={
          confirmAction === "delete"
            ? "Excluir produto"
            : confirmTarget?.ativo
            ? "Inativar produto"
            : "Reativar produto"
        }
        description={
          confirmAction === "delete"
            ? `Tem certeza que deseja excluir permanentemente "${confirmTarget?.nome}" (${confirmTarget?.codigo})?`
            : confirmTarget?.ativo
            ? `Deseja inativar "${confirmTarget?.nome}"? O histórico do produto será preservado.`
            : `Deseja reativar "${confirmTarget?.nome}" no catálogo?`
        }
        confirmLabel={
          confirmAction === "delete"
            ? "Excluir"
            : confirmTarget?.ativo
            ? "Inativar"
            : "Reativar"
        }
        danger={confirmAction === "delete"}
        isSubmitting={isMutating}
        onConfirm={executarConfirmacao}
        onClose={fecharConfirmacao}
      />
    </>
  );
}

export default ProdutosManager;
