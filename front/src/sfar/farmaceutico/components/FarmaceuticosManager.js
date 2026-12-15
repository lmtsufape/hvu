import React, { useCallback, useEffect, useMemo, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import RedefinirSenhaModal from "../../shared/components/RedefinirSenhaModal";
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
  alterarStatusFarmaceutico,
  getMeuPerfilFarmaceutico,
  listarFarmaceuticos,
  redefinirSenhaFarmaceutico,
} from "../services/farmaceuticoService";
import { extractApiErrorMessage } from "../utils/farmaceuticoUtils";
import FarmaceuticoFormModal from "./FarmaceuticoFormModal";

function FarmaceuticosManager() {
  const [farmaceuticos, setFarmaceuticos] = useState([]);
  const [meuId, setMeuId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [resetTarget, setResetTarget] = useState(null);
  const [statusTarget, setStatusTarget] = useState(null);
  const [isTogglingStatus, setIsTogglingStatus] = useState(false);

  const carregarFarmaceuticos = useCallback(async () => {
    setLoading(true);
    try {
      const [lista, perfil] = await Promise.all([
        listarFarmaceuticos(),
        getMeuPerfilFarmaceutico().catch(() => null),
      ]);
      setFarmaceuticos(Array.isArray(lista) ? lista : []);
      setMeuId(perfil?.id ?? null);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          "Não foi possível carregar a equipe de farmacêuticos."
        )
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    carregarFarmaceuticos();
  }, [carregarFarmaceuticos]);

  const filtrados = useMemo(() => {
    const q = termo.trim().toLowerCase();
    if (!q) return farmaceuticos;
    return farmaceuticos.filter((f) => {
      const nome = String(f.nome || "").toLowerCase();
      const email = String(f.email || "").toLowerCase();
      const crf = String(f.crf || "").toLowerCase();
      return nome.includes(q) || email.includes(q) || crf.includes(q);
    });
  }, [farmaceuticos, termo]);

  const totalAtivos = useMemo(
    () => farmaceuticos.filter((f) => f.ativo !== false).length,
    [farmaceuticos]
  );

  const abrirNovo = () => {
    setEditingId(null);
    setFormOpen(true);
  };

  const abrirEdicao = (id) => {
    setEditingId(id);
    setFormOpen(true);
  };

  const confirmarAlterarStatus = async () => {
    if (!statusTarget || isTogglingStatus) return;
    setIsTogglingStatus(true);
    const proximoAtivo = statusTarget.ativo === false;
    try {
      await alterarStatusFarmaceutico(statusTarget.id, proximoAtivo);
      toast.success(
        proximoAtivo
          ? `${statusTarget.nome} reativado(a) com sucesso.`
          : `${statusTarget.nome} inativado(a) e bloqueado(a) para login.`
      );
      setStatusTarget(null);
      await carregarFarmaceuticos();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível alterar o status do farmacêutico.")
      );
    } finally {
      setIsTogglingStatus(false);
    }
  };

  const columns = [
    {
      key: "nome",
      label: "Farmacêutico(a)",
      render: (row) => (
        <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
          {row.nome}
          {meuId && row.id === meuId ? (
            <span
              style={{
                marginLeft: 8,
                fontSize: "0.75rem",
                fontWeight: 500,
                color: "var(--sfar-text-muted)",
              }}
            >
              (você)
            </span>
          ) : null}
        </div>
      ),
    },
    {
      key: "crf",
      label: "CRF",
      render: (row) => (
        <StatusBadge tone="info" icon="shield">
          {row.crf}
        </StatusBadge>
      ),
    },
    {
      key: "email",
      label: "E-mail",
      render: (row) => row.email || "—",
    },
    {
      key: "telefone",
      label: "Telefone",
      render: (row) => row.telefone || "—",
    },
    {
      key: "ativo",
      label: "Status",
      render: (row) =>
        row.ativo !== false ? (
          <StatusBadge tone="success" icon="circleCheck">
            Ativo
          </StatusBadge>
        ) : (
          <StatusBadge tone="danger" icon="ban">
            Inativo
          </StatusBadge>
        ),
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) => {
        const isProprio = meuId != null && row.id === meuId;
        const isAtivo = row.ativo !== false;
        return (
          <div className={ui.actionsCell}>
            <button
              type="button"
              className={ui.iconBtn}
              title="Editar farmacêutico"
              aria-label={`Editar ${row.nome}`}
              onClick={() => abrirEdicao(row.id)}
            >
              <SfarIcon name="edit" size={14} />
            </button>
            <button
              type="button"
              className={ui.iconBtn}
              title="Redefinir senha"
              aria-label={`Redefinir senha de ${row.nome}`}
              onClick={() => setResetTarget(row)}
            >
              <SfarIcon name="key" size={14} />
            </button>
            <button
              type="button"
              className={ui.iconBtn}
              title={
                isProprio
                  ? "Você não pode inativar o próprio usuário"
                  : isAtivo
                  ? "Inativar farmacêutico"
                  : "Reativar farmacêutico"
              }
              aria-label={isAtivo ? `Inativar ${row.nome}` : `Reativar ${row.nome}`}
              disabled={isProprio}
              style={isProprio ? { opacity: 0.4, cursor: "not-allowed" } : undefined}
              onClick={() => setStatusTarget(row)}
            >
              <SfarIcon name={isAtivo ? "toggleOn" : "toggleOff"} size={15} />
            </button>
          </div>
        );
      },
    },
  ];

  return (
    <>
      <PageHeader
        icon="doctor"
        title="Equipe Farmacêutica (SFAR)"
        subtitle="Gerencie os farmacêuticos habilitados com registro no CRF, controle ativações/desligamentos e redefina senhas sem depender do servidor."
        actions={
          <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
            Novo Farmacêutico
          </SfarButton>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Farmacêuticos ativos"
          value={loading ? "..." : totalAtivos}
          hint="Contas habilitadas para login na SFAR"
          icon="doctor"
          tone="primary"
        />
        <KpiCard
          label="Total cadastrado"
          value={loading ? "..." : farmaceuticos.length}
          hint={`${farmaceuticos.length - totalAtivos} inativo(s)`}
          icon="shield"
          tone="info"
        />
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Buscar por nome, CRF ou e-mail..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
            aria-label="Buscar farmacêuticos"
          />
        </div>

        {termo && (
          <SfarButton variant="ghost" icon="close" onClick={() => setTermo("")}>
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      <DataTable
        columns={columns}
        data={filtrados}
        emptyIcon="doctor"
        emptyTitle={loading ? "Carregando equipe..." : "Nenhum farmacêutico encontrado"}
        emptyDescription={
          termo.trim()
            ? "Nenhum profissional corresponde ao filtro informado."
            : "Cadastre o primeiro membro da equipe farmacêutica para habilitar o acesso."
        }
        emptyAction={
          !loading &&
          !termo.trim() && (
            <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
              Cadastrar Farmacêutico
            </SfarButton>
          )
        }
        footerText={`${filtrados.length} farmacêutico(s) listado(s)`}
      />

      <FarmaceuticoFormModal
        open={formOpen}
        farmaceuticoId={editingId}
        onClose={() => setFormOpen(false)}
        onSaved={carregarFarmaceuticos}
      />

      <RedefinirSenhaModal
        open={Boolean(resetTarget)}
        usuarioNome={resetTarget?.nome}
        usuarioSubtitulo={resetTarget?.crf || resetTarget?.email}
        onConfirm={(novaSenha) => redefinirSenhaFarmaceutico(resetTarget.id, novaSenha)}
        onClose={() => setResetTarget(null)}
      />

      <ConfirmModal
        open={Boolean(statusTarget)}
        title={
          statusTarget?.ativo === false
            ? "Reativar Farmacêutico"
            : "Inativar Farmacêutico"
        }
        message={
          statusTarget?.ativo === false
            ? `Deseja reativar ${statusTarget?.nome} (${statusTarget?.crf}) e liberar novamente o acesso ao sistema?`
            : `Deseja inativar ${statusTarget?.nome} (${statusTarget?.crf})? O login deste usuário será bloqueado imediatamente.`
        }
        confirmLabel={statusTarget?.ativo === false ? "Reativar" : "Inativar"}
        confirmVariant={statusTarget?.ativo === false ? "primary" : "danger"}
        isSubmitting={isTogglingStatus}
        onConfirm={confirmarAlterarStatus}
        onClose={() => setStatusTarget(null)}
      />
    </>
  );
}

export default FarmaceuticosManager;
