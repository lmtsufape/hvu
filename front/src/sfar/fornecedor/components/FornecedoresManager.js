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
  listarFornecedores,
  alterarStatusFornecedor,
  excluirFornecedor,
} from "../services/fornecedorService";
import { formatCnpj, extractApiErrorMessage } from "../utils/fornecedorUtils";
import FornecedorFormModal from "./FornecedorFormModal";

function FornecedoresManager() {
  const [fornecedores, setFornecedores] = useState([]);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [filtroAtivo, setFiltroAtivo] = useState("");

  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [confirmTarget, setConfirmTarget] = useState(null);
  const [confirmAction, setConfirmAction] = useState(null);
  const [isMutating, setIsMutating] = useState(false);

  const carregarFornecedores = useCallback(async () => {
    setLoading(true);
    try {
      const ativoParam = filtroAtivo === "" ? undefined : filtroAtivo === "true";
      const data = await listarFornecedores({ termo, ativo: ativoParam });
      setFornecedores(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar os fornecedores.")
      );
    } finally {
      setLoading(false);
    }
  }, [termo, filtroAtivo]);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregarFornecedores();
    }, 250);
    return () => clearTimeout(timer);
  }, [carregarFornecedores]);

  const resumo = useMemo(() => {
    const ativos = fornecedores.filter((f) => f.ativo).length;
    return { total: fornecedores.length, ativos, inativos: fornecedores.length - ativos };
  }, [fornecedores]);

  const abrirNovo = () => {
    setEditingId(null);
    setFormOpen(true);
  };

  const abrirEdicao = (id) => {
    setEditingId(id);
    setFormOpen(true);
  };

  const solicitarToggleStatus = (fornecedor) => {
    setConfirmTarget(fornecedor);
    setConfirmAction("toggle");
  };

  const solicitarExclusao = (fornecedor) => {
    setConfirmTarget(fornecedor);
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
        await alterarStatusFornecedor(confirmTarget.id, novoStatus);
        toast.success(
          novoStatus
            ? "Fornecedor ativado com sucesso."
            : "Fornecedor inativado preservando o histórico."
        );
      } else if (confirmAction === "delete") {
        await excluirFornecedor(confirmTarget.id);
        toast.success("Fornecedor excluído com sucesso.");
      }
      setConfirmTarget(null);
      setConfirmAction(null);
      await carregarFornecedores();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          confirmAction === "delete"
            ? "Não foi possível excluir o fornecedor. Verifique se ele possui notas vinculadas."
            : "Não foi possível alterar o status do fornecedor."
        )
      );
    } finally {
      setIsMutating(false);
    }
  };

  const columns = [
    {
      key: "nome",
      label: "Fornecedor",
      render: (f) => (
        <div>
          <div style={{ fontWeight: 600 }}>{f.nome}</div>
          {f.nomeFantasia && (
            <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
              {f.nomeFantasia}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "cnpj",
      label: "CNPJ",
      render: (f) => <code>{formatCnpj(f.cnpj)}</code>,
    },
    {
      key: "contato",
      label: "Contato",
      render: (f) => f.contato || "—",
    },
    {
      key: "email",
      label: "E-mail",
      render: (f) => f.email || "—",
    },
    {
      key: "ativo",
      label: "Status",
      render: (f) =>
        f.ativo ? (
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
      render: (f) => (
        <div className={ui.actionsCell}>
          <button
            type="button"
            className={ui.iconBtn}
            title="Editar fornecedor"
            onClick={() => abrirEdicao(f.id)}
          >
            <SfarIcon name="edit" size={14} />
          </button>
          <button
            type="button"
            className={ui.iconBtn}
            title={f.ativo ? "Inativar fornecedor" : "Reativar fornecedor"}
            onClick={() => solicitarToggleStatus(f)}
          >
            <SfarIcon name={f.ativo ? "toggleOn" : "toggleOff"} size={15} />
          </button>
          <button
            type="button"
            className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
            title="Excluir fornecedor"
            onClick={() => solicitarExclusao(f)}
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
        icon="supplier"
        title="Fornecedores"
        subtitle="Gerencie fornecedores homologados para notas fiscais e entradas de estoque da farmácia."
        actions={
          <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
            Novo Fornecedor
          </SfarButton>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Fornecedores encontrados"
          value={loading ? "..." : resumo.total}
          hint="Conforme filtros aplicados"
          icon="supplier"
          tone="primary"
        />
        <KpiCard
          label="Fornecedores ativos"
          value={loading ? "..." : resumo.ativos}
          hint="Disponíveis para notas de entrada"
          icon="circleCheck"
          tone="info"
        />
        <KpiCard
          label="Fornecedores inativos"
          value={loading ? "..." : resumo.inativos}
          hint="Mantidos apenas para rastreabilidade"
          icon="ban"
          tone="warning"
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
            placeholder="Pesquisar por razão social, nome fantasia, CNPJ, contato ou e-mail..."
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

        {(termo || filtroAtivo) && (
          <SfarButton
            variant="ghost"
            icon="close"
            onClick={() => {
              setTermo("");
              setFiltroAtivo("");
            }}
          >
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      <DataTable
        columns={columns}
        data={fornecedores}
        emptyIcon="supplier"
        emptyTitle={loading ? "Carregando fornecedores..." : "Nenhum fornecedor encontrado"}
        emptyDescription={
          loading
            ? "Buscando fornecedores cadastrados na farmácia."
            : "Ajuste os filtros ou cadastre o primeiro fornecedor."
        }
        emptyAction={
          !loading && (
            <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
              Cadastrar fornecedor
            </SfarButton>
          )
        }
        footerText={`Exibindo ${fornecedores.length} fornecedor(es)`}
      />

      <FornecedorFormModal
        open={formOpen}
        fornecedorId={editingId}
        onClose={() => setFormOpen(false)}
        onSaved={carregarFornecedores}
      />

      <ConfirmModal
        open={Boolean(confirmTarget)}
        title={
          confirmAction === "delete"
            ? "Excluir fornecedor"
            : confirmTarget?.ativo
            ? "Inativar fornecedor"
            : "Reativar fornecedor"
        }
        description={
          confirmAction === "delete"
            ? `Tem certeza que deseja excluir permanentemente "${confirmTarget?.nome}"?`
            : confirmTarget?.ativo
            ? `Deseja inativar "${confirmTarget?.nome}"? O histórico de entradas será preservado.`
            : `Deseja reativar "${confirmTarget?.nome}"?`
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

export default FornecedoresManager;
