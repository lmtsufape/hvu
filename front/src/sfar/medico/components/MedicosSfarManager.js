import React, { useCallback, useEffect, useState } from "react";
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
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  listarMedicosSfar,
  redefinirSenhaMedicoSfar,
} from "../services/medicoSfarService";
import { extractApiErrorMessage } from "../utils/medicoSfarUtils";
import MedicoSfarFormModal from "./MedicoSfarFormModal";

function MedicosSfarManager() {
  const [medicos, setMedicos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [formOpen, setFormOpen] = useState(false);
  const [resetTarget, setResetTarget] = useState(null);

  const carregarMedicos = useCallback(async (busca = "") => {
    setLoading(true);
    try {
      const data = await listarMedicosSfar(busca);
      setMedicos(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar a lista de médicos.")
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregarMedicos(termo);
    }, 200);
    return () => clearTimeout(timer);
  }, [termo, carregarMedicos]);

  const columns = [
    {
      key: "nome",
      label: "Médico(a)",
      render: (row) => (
        <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
          {row.nome}
        </div>
      ),
    },
    {
      key: "crmv",
      label: "CRMV",
      render: (row) => (
        <StatusBadge tone="info" icon="stethoscope">
          {row.crmv || "—"}
        </StatusBadge>
      ),
    },
    {
      key: "cpf",
      label: "CPF",
      render: (row) => row.cpf || "—",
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
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) => (
        <div className={ui.actionsCell}>
          <button
            type="button"
            className={ui.iconBtn}
            title="Redefinir senha do médico"
            aria-label={`Redefinir senha de ${row.nome}`}
            onClick={() => setResetTarget(row)}
          >
            <SfarIcon name="key" size={14} />
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="stethoscope"
        title="Médicos Veterinários (SFAR)"
        subtitle="Consulte médicos já cadastrados no HVU e cadastre novos médicos ou residentes diretamente pela farmácia, com autonomia para redefinir senhas."
        actions={
          <SfarButton variant="primary" icon="plus" onClick={() => setFormOpen(true)}>
            Novo Médico
          </SfarButton>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Médicos exibidos"
          value={loading ? "..." : medicos.length}
          hint={
            termo.trim()
              ? "Resultado para o filtro informado"
              : "Habilitados a realizar solicitações na SFAR"
          }
          icon="stethoscope"
          tone="primary"
        />
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Buscar por nome, CRMV, CPF ou e-mail..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
            aria-label="Buscar médicos veterinários"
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
        data={medicos}
        emptyIcon="stethoscope"
        emptyTitle={loading ? "Carregando médicos..." : "Nenhum médico encontrado"}
        emptyDescription={
          termo.trim()
            ? "Nenhum médico corresponde aos termos informados."
            : "Cadastre um médico veterinário para liberar o acesso imediato às solicitações da farmácia."
        }
        emptyAction={
          !loading &&
          !termo.trim() && (
            <SfarButton variant="primary" icon="plus" onClick={() => setFormOpen(true)}>
              Cadastrar Médico
            </SfarButton>
          )
        }
        footerText={`${medicos.length} médico(s) listado(s)`}
      />

      <MedicoSfarFormModal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onSaved={() => carregarMedicos(termo)}
      />

      <RedefinirSenhaModal
        open={Boolean(resetTarget)}
        usuarioNome={resetTarget?.nome}
        usuarioSubtitulo={resetTarget?.crmv || resetTarget?.email}
        onConfirm={(novaSenha) => redefinirSenhaMedicoSfar(resetTarget.id, novaSenha)}
        onClose={() => setResetTarget(null)}
      />
    </>
  );
}

export default MedicosSfarManager;
