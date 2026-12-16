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
  alterarEscopoAcessoMedicoSfar,
  listarMedicosSfar,
  redefinirSenhaMedicoSfar,
} from "../services/medicoSfarService";
import { extractApiErrorMessage } from "../utils/medicoSfarUtils";
import MedicoSfarFormModal from "./MedicoSfarFormModal";

function MedicosSfarManager() {
  const [medicos, setMedicos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [filtroEscopo, setFiltroEscopo] = useState("TODOS");
  const [formOpen, setFormOpen] = useState(false);
  const [resetTarget, setResetTarget] = useState(null);
  const [escopoTarget, setEscopoTarget] = useState(null);
  const [updatingEscopo, setUpdatingEscopo] = useState(false);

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

  const totalSomenteFarmacia = useMemo(
    () => medicos.filter((m) => Boolean(m.somenteFarmacia)).length,
    [medicos]
  );

  const totalHvuCompleto = useMemo(
    () => medicos.length - totalSomenteFarmacia,
    [medicos.length, totalSomenteFarmacia]
  );

  const medicosFiltrados = useMemo(() => {
    if (filtroEscopo === "SOMENTE_FARMACIA") {
      return medicos.filter((m) => Boolean(m.somenteFarmacia));
    }
    if (filtroEscopo === "HVU_COMPLETO") {
      return medicos.filter((m) => !m.somenteFarmacia);
    }
    return medicos;
  }, [medicos, filtroEscopo]);

  const handleConfirmarAlteracaoEscopo = async () => {
    if (!escopoTarget || updatingEscopo) return;
    const proximoSomenteFarmacia = !Boolean(escopoTarget.somenteFarmacia);
    setUpdatingEscopo(true);
    try {
      await alterarEscopoAcessoMedicoSfar(escopoTarget.id, proximoSomenteFarmacia);
      toast.success(
        proximoSomenteFarmacia
          ? `Acesso de ${escopoTarget.nome} definido para Somente Farmácia (SFAR).`
          : `Acesso de ${escopoTarget.nome} liberado para HVU Completo + Farmácia.`
      );
      setEscopoTarget(null);
      await carregarMedicos(termo);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível alterar o escopo de acesso.")
      );
    } finally {
      setUpdatingEscopo(false);
    }
  };

  const columns = [
    {
      key: "nome",
      label: "Médico(a) / Solicitante",
      render: (row) => (
        <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
          {row.nome}
        </div>
      ),
    },
    {
      key: "crmv",
      label: "CRMV / Registro",
      render: (row) =>
        row.crmv ? (
          <StatusBadge tone="info" icon="stethoscope">
            {row.crmv}
          </StatusBadge>
        ) : (
          <StatusBadge tone="neutral">Sem registro</StatusBadge>
        ),
    },
    {
      key: "escopo",
      label: "Acesso no Sistema",
      render: (row) =>
        row.somenteFarmacia ? (
          <StatusBadge tone="purple" icon="pharmacy">
            Somente Farmácia
          </StatusBadge>
        ) : (
          <StatusBadge tone="success" icon="stethoscope">
            HVU Completo + SFAR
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
          <SfarButton
            size="sm"
            variant={row.somenteFarmacia ? "secondary" : "ghost"}
            icon={row.somenteFarmacia ? "toggleOn" : "toggleOff"}
            title={
              row.somenteFarmacia
                ? "Liberar acesso completo ao HVU (Agendamentos e Fichas)"
                : "Ocultar Agendamentos e Fichas (deixar Somente Farmácia)"
            }
            aria-label={`Alterar escopo de acesso de ${row.nome}`}
            onClick={() => setEscopoTarget(row)}
          >
            {row.somenteFarmacia ? "Liberar HVU" : "Só Farmácia"}
          </SfarButton>
          <button
            type="button"
            className={ui.iconBtn}
            title="Redefinir senha"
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
        title="Médicos e Solicitantes (SFAR)"
        subtitle="Cadastre médicos, residentes, patologistas ou docentes pela farmácia, controle quem vê Agendamentos/Fichas do HVU ou apenas a Farmácia e redefina senhas com autonomia."
        actions={
          <SfarButton variant="primary" icon="plus" onClick={() => setFormOpen(true)}>
            Novo Solicitante
          </SfarButton>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Solicitantes cadastrados"
          value={loading ? "..." : medicos.length}
          hint={
            termo.trim()
              ? "Resultado para o filtro informado"
              : "Habilitados a realizar solicitações na SFAR"
          }
          icon="stethoscope"
          tone="primary"
          onClick={() => setFiltroEscopo("TODOS")}
        />
        <KpiCard
          label="HVU Completo + Farmácia"
          value={loading ? "..." : totalHvuCompleto}
          hint="Acessam Agendamentos, Fichas e Farmácia"
          icon="calendarCheck"
          tone="info"
          onClick={() => setFiltroEscopo("HVU_COMPLETO")}
        />
        <KpiCard
          label="Somente Farmácia (SFAR)"
          value={loading ? "..." : totalSomenteFarmacia}
          hint="Oculta Agendamentos e Fichas Clínicas"
          icon="pharmacy"
          tone="purple"
          onClick={() => setFiltroEscopo("SOMENTE_FARMACIA")}
        />
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Buscar por nome, CRMV/SIAPE, CPF ou e-mail..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
            aria-label="Buscar médicos e solicitantes"
          />
        </div>

        <select
          className={ui.selectInput}
          value={filtroEscopo}
          onChange={(e) => setFiltroEscopo(e.target.value)}
          aria-label="Filtrar por escopo de acesso"
        >
          <option value="TODOS">Todos os acessos</option>
          <option value="HVU_COMPLETO">HVU Completo + Farmácia</option>
          <option value="SOMENTE_FARMACIA">Somente Farmácia (SFAR)</option>
        </select>

        {(termo || filtroEscopo !== "TODOS") && (
          <SfarButton
            variant="ghost"
            icon="close"
            onClick={() => {
              setTermo("");
              setFiltroEscopo("TODOS");
            }}
          >
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      <DataTable
        columns={columns}
        data={medicosFiltrados}
        loading={loading}
        emptyIcon="stethoscope"
        emptyTitle="Nenhum solicitante encontrado"
        emptyDescription={
          termo.trim() || filtroEscopo !== "TODOS"
            ? "Nenhum cadastro corresponde aos filtros informados."
            : "Cadastre um médico ou solicitante para liberar o acesso imediato às solicitações da farmácia."
        }
        emptyAction={
          !loading &&
          !termo.trim() &&
          filtroEscopo === "TODOS" && (
            <SfarButton variant="primary" icon="plus" onClick={() => setFormOpen(true)}>
              Cadastrar Solicitante
            </SfarButton>
          )
        }
        footerText={`${medicosFiltrados.length} solicitante(s) listado(s)`}
      />

      <MedicoSfarFormModal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onSaved={() => carregarMedicos(termo)}
      />

      <ConfirmModal
        open={Boolean(escopoTarget)}
        title={
          escopoTarget?.somenteFarmacia
            ? "Liberar acesso completo ao HVU?"
            : "Restringir acesso para Somente Farmácia?"
        }
        description={
          escopoTarget?.somenteFarmacia
            ? `${escopoTarget?.nome} passará a visualizar também Agendamentos, Pacientes e Fichas Clínicas do HVU, além da Farmácia SFAR.`
            : `${escopoTarget?.nome} passará a visualizar apenas o módulo da Farmácia (SFAR), ocultando Agendamentos e Fichas Clínicas no sistema.`
        }
        confirmLabel={
          escopoTarget?.somenteFarmacia
            ? "Liberar HVU Completo"
            : "Definir Somente Farmácia"
        }
        isSubmitting={updatingEscopo}
        onConfirm={handleConfirmarAlteracaoEscopo}
        onClose={() => setEscopoTarget(null)}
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
