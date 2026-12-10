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
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import { formatCpf, onlyDigits } from "../../farmaceutico/utils/farmaceuticoUtils";
import {
  listarAcessosFisicos,
  registrarAcessoFisico,
  registrarSaidaAcessoFisico,
} from "../services/estoqueService";
import { formatDateTimeBr, extractApiErrorMessage } from "../utils/estoqueUtils";

const EMPTY_ACESSO = {
  nomeVisitante: "",
  cpf: "",
  finalidade: "",
  acompanhante: "",
  observacao: "",
};

function AcessosFisicosManager() {
  const [acessos, setAcessos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [dataInicio, setDataInicio] = useState("");
  const [dataFim, setDataFim] = useState("");

  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState(EMPTY_ACESSO);
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [registrandoSaidaId, setRegistrandoSaidaId] = useState(null);

  const carregarAcessos = useCallback(async () => {
    setLoading(true);
    try {
      const data = await listarAcessosFisicos({
        termo,
        dataInicio: dataInicio || undefined,
        dataFim: dataFim || undefined,
      });
      setAcessos(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os registros de acesso."));
    } finally {
      setLoading(false);
    }
  }, [termo, dataInicio, dataFim]);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregarAcessos();
    }, 220);
    return () => clearTimeout(timer);
  }, [carregarAcessos]);

  const metricas = useMemo(() => {
    const emAndamento = acessos.filter((a) => !a.dataHoraSaida).length;
    return {
      total: acessos.length,
      emAndamento,
      finalizados: acessos.length - emAndamento,
    };
  }, [acessos]);

  const validateForm = (current) => {
    const errs = {};
    if (!String(current.nomeVisitante || "").trim()) {
      errs.nomeVisitante = "Informe o nome do visitante ou prestador.";
    }
    if (onlyDigits(current.cpf).length !== 11) {
      errs.cpf = "Informe um CPF com 11 dígitos.";
    }
    if (!String(current.finalidade || "").trim()) {
      errs.finalidade = "Informe a finalidade do acesso.";
    }
    if (!String(current.acompanhante || "").trim()) {
      errs.acompanhante = "Informe o servidor acompanhante.";
    }
    return errs;
  };

  const handleRegistrarEntrada = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;
    const errs = validateForm(form);
    setErrors(errs);
    if (Object.keys(errs).length > 0) return;

    setIsSubmitting(true);
    try {
      await registrarAcessoFisico({
        nomeVisitante: form.nomeVisitante.trim(),
        cpf: formatCpf(form.cpf),
        finalidade: form.finalidade.trim(),
        acompanhante: form.acompanhante.trim(),
        observacao: form.observacao.trim() || null,
      });
      toast.success("Entrada física registrada com sucesso.");
      setModalOpen(false);
      setForm(EMPTY_ACESSO);
      setErrors({});
      await carregarAcessos();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível registrar o acesso físico."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleRegistrarSaida = async (acesso) => {
    if (registrandoSaidaId !== null) return;
    setRegistrandoSaidaId(acesso.id);
    try {
      await registrarSaidaAcessoFisico(acesso.id, {});
      toast.success("Saída registrada com sucesso.");
      await carregarAcessos();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível registrar a saída."));
    } finally {
      setRegistrandoSaidaId(null);
    }
  };

  const columns = [
    {
      key: "visitante",
      label: "Visitante / Prestador",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 600 }}>{row.nomeVisitante}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>CPF {row.cpf}</div>
        </div>
      ),
    },
    {
      key: "finalidade",
      label: "Finalidade",
      render: (row) => (
        <div>
          <div>{row.finalidade}</div>
          {row.observacao && (
            <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>{row.observacao}</div>
          )}
        </div>
      ),
    },
    {
      key: "acompanhante",
      label: "Acompanhante",
      render: (row) => (
        <div>
          <div>{row.acompanhante}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            Resp.: {row.farmaceuticoNome}
          </div>
        </div>
      ),
    },
    {
      key: "horario",
      label: "Entrada / Saída",
      render: (row) => (
        <div>
          <div>Entrada: {formatDateTimeBr(row.dataHoraEntrada)}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            Saída: {row.dataHoraSaida ? formatDateTimeBr(row.dataHoraSaida) : "Em andamento"}
          </div>
        </div>
      ),
    },
    {
      key: "status",
      label: "Status",
      render: (row) =>
        row.dataHoraSaida ? (
          <StatusBadge tone="neutral" icon="circleCheck">
            Finalizado
          </StatusBadge>
        ) : (
          <StatusBadge tone="warning" icon="clock">
            Na farmácia
          </StatusBadge>
        ),
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) =>
        !row.dataHoraSaida ? (
          <div className={ui.actionsCell}>
            <SfarButton
              size="sm"
              variant="secondary"
              icon="check"
              disabled={registrandoSaidaId === row.id}
              onClick={() => handleRegistrarSaida(row)}
            >
              {registrandoSaidaId === row.id ? "Salvando..." : "Registrar Saída"}
            </SfarButton>
          </div>
        ) : (
          <span style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>—</span>
        ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="shield"
        title="Controle de Acesso Físico à Farmácia"
        subtitle="Registro eletrônico de entrada e saída de terceiros, manutenção e visitantes acompanhados"
        actions={
          <SfarButton
            variant="primary"
            icon="plus"
            onClick={() => {
              setForm(EMPTY_ACESSO);
              setErrors({});
              setModalOpen(true);
            }}
          >
            Registrar Entrada
          </SfarButton>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Registros no período"
          value={loading ? "..." : metricas.total}
          hint="Total de acessos registrados"
          icon="shield"
          tone="primary"
        />
        <KpiCard
          label="Em andamento"
          value={loading ? "..." : metricas.emAndamento}
          hint="Visitantes com saída pendente"
          icon="clock"
          tone="warning"
        />
        <KpiCard
          label="Finalizados"
          value={loading ? "..." : metricas.finalizados}
          hint="Entrada e saída encerradas"
          icon="circleCheck"
          tone="info"
        />
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Buscar por nome, CPF, finalidade ou acompanhante..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
          />
        </div>
        <input
          type="date"
          className={ui.selectInput}
          aria-label="Data inicial"
          value={dataInicio}
          onChange={(e) => setDataInicio(e.target.value)}
        />
        <input
          type="date"
          className={ui.selectInput}
          aria-label="Data final"
          value={dataFim}
          onChange={(e) => setDataFim(e.target.value)}
        />
        {(termo || dataInicio || dataFim) && (
          <SfarButton
            variant="ghost"
            size="sm"
            icon="close"
            onClick={() => {
              setTermo("");
              setDataInicio("");
              setDataFim("");
            }}
          >
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      <DataTable
        columns={columns}
        data={acessos}
        rowKey={(row) => row.id}
        emptyIcon="shield"
        emptyTitle={loading ? "Carregando acessos..." : "Nenhum acesso físico registrado"}
        emptyDescription="Registre a entrada de terceiros ou prestadores acompanhados na área restrita da farmácia."
        footerText={`${acessos.length} registro(s) encontrado(s)`}
      />

      {modalOpen && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="shield" size={18} />
                <h2 className={ui.modalTitle}>Registrar Entrada de Terceiro</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() => setModalOpen(false)}
                disabled={isSubmitting}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleRegistrarEntrada}>
              <div className={ui.modalBody}>
                <div className={ui.formGrid}>
                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>
                      Nome do Visitante / Prestador <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="text"
                      className={`${ui.formControl} ${errors.nomeVisitante ? ui.formControlError : ""}`}
                      value={form.nomeVisitante}
                      onChange={(e) => setForm((p) => ({ ...p, nomeVisitante: e.target.value }))}
                    />
                    {errors.nomeVisitante && (
                      <span className={ui.formErrorText}>{errors.nomeVisitante}</span>
                    )}
                  </div>

                  <div className={ui.formGroup}>
                    <label className={ui.formLabel}>
                      CPF <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="text"
                      className={`${ui.formControl} ${errors.cpf ? ui.formControlError : ""}`}
                      value={form.cpf}
                      onChange={(e) => setForm((p) => ({ ...p, cpf: formatCpf(e.target.value) }))}
                      placeholder="000.000.000-00"
                    />
                    {errors.cpf && <span className={ui.formErrorText}>{errors.cpf}</span>}
                  </div>

                  <div className={ui.formGroup}>
                    <label className={ui.formLabel}>
                      Servidor Acompanhante <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="text"
                      className={`${ui.formControl} ${errors.acompanhante ? ui.formControlError : ""}`}
                      value={form.acompanhante}
                      onChange={(e) => setForm((p) => ({ ...p, acompanhante: e.target.value }))}
                    />
                    {errors.acompanhante && (
                      <span className={ui.formErrorText}>{errors.acompanhante}</span>
                    )}
                  </div>

                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>
                      Finalidade do Acesso <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="text"
                      className={`${ui.formControl} ${errors.finalidade ? ui.formControlError : ""}`}
                      value={form.finalidade}
                      onChange={(e) => setForm((p) => ({ ...p, finalidade: e.target.value }))}
                      placeholder="Ex.: Manutenção preventiva de câmara fria"
                    />
                    {errors.finalidade && (
                      <span className={ui.formErrorText}>{errors.finalidade}</span>
                    )}
                  </div>

                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>Observações</label>
                    <textarea
                      className={`${ui.formControl} ${ui.formTextarea}`}
                      value={form.observacao}
                      onChange={(e) => setForm((p) => ({ ...p, observacao: e.target.value }))}
                    />
                  </div>
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  onClick={() => setModalOpen(false)}
                  disabled={isSubmitting}
                >
                  Cancelar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Registrando..." : "Confirmar Entrada"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}

export default AcessosFisicosManager;
