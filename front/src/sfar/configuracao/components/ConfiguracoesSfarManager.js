import React, { useCallback, useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  KpiCard,
  StatusBadge,
  DataTable,
  ConfirmModal,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  atualizarConfiguracaoSfar,
  atualizarFeriadoSfar,
  buscarConfiguracaoSfar,
  cadastrarFeriadoSfar,
  executarRotinasSfar,
  listarFeriadosSfar,
  removerFeriadoSfar,
  restaurarPadroesConfiguracaoSfar,
} from "../services/configuracaoSfarService";
import {
  buildAtualizarConfiguracaoPayload,
  buildCriarFeriadoPayload,
  extractApiErrorMessage,
  formatDateTimeLocalBr,
  formatPeriodoFeriadoBr,
  getAnoAtualLocal,
  normalizeTimeInput,
  validateConfiguracaoSfarForm,
  validateFeriadoSfarForm,
} from "../utils/configuracaoSfarUtils";

const DEFAULT_FORM = {
  inicioManha: "07:30",
  fimManha: "12:00",
  inicioTarde: "13:00",
  fimTarde: "16:30",
  janelaKitInicio: "08:30",
  janelaKitFim: "15:00",
  diasUteisRetirada: 4,
  diasUteisProrrogacaoRetirada: 4,
  horasUteisContingencia: 48,
  horasAntecedenciaKit: 24,
  diasUteisDevolucaoKit: 3,
  diasAlertaVencimento: 60,
  diasItemOcioso: 90,
};

function mapConfigToForm(data) {
  if (!data) return DEFAULT_FORM;
  return {
    inicioManha: normalizeTimeInput(data.inicioManha, "07:30"),
    fimManha: normalizeTimeInput(data.fimManha, "12:00"),
    inicioTarde: normalizeTimeInput(data.inicioTarde, "13:00"),
    fimTarde: normalizeTimeInput(data.fimTarde, "16:30"),
    janelaKitInicio: normalizeTimeInput(data.janelaKitInicio, "08:30"),
    janelaKitFim: normalizeTimeInput(data.janelaKitFim, "15:00"),
    diasUteisRetirada: data.diasUteisRetirada ?? 4,
    diasUteisProrrogacaoRetirada: data.diasUteisProrrogacaoRetirada ?? 4,
    horasUteisContingencia: data.horasUteisContingencia ?? 48,
    horasAntecedenciaKit: data.horasAntecedenciaKit ?? 24,
    diasUteisDevolucaoKit: data.diasUteisDevolucaoKit ?? 3,
    diasAlertaVencimento: data.diasAlertaVencimento ?? 60,
    diasItemOcioso: data.diasItemOcioso ?? 90,
  };
}

function ConfiguracoesSfarManager() {
  const [abaAtiva, setAbaAtiva] = useState("parametros");

  const [form, setForm] = useState(DEFAULT_FORM);
  const [metaAtualizacao, setMetaAtualizacao] = useState({
    atualizadoEm: null,
    atualizadoPorNome: null,
  });
  const [formErrors, setFormErrors] = useState({});
  const [loadingConfig, setLoadingConfig] = useState(true);
  const [savingConfig, setSavingConfig] = useState(false);
  const [confirmRestaurarOpen, setConfirmRestaurarOpen] = useState(false);

  const [anoFeriados, setAnoFeriados] = useState(getAnoAtualLocal());
  const [feriados, setFeriados] = useState([]);
  const [loadingFeriados, setLoadingFeriados] = useState(false);
  const [novoFeriado, setNovoFeriado] = useState({
    data: "",
    dataFim: "",
    descricao: "",
    recorrenteAnual: false,
  });
  const [editandoFeriadoId, setEditandoFeriadoId] = useState(null);
  const [feriadoErrors, setFeriadoErrors] = useState({});
  const [savingFeriado, setSavingFeriado] = useState(false);
  const [feriadoRemover, setFeriadoRemover] = useState(null);
  const [removendoFeriado, setRemovendoFeriado] = useState(false);

  const [executandoRotinas, setExecutandoRotinas] = useState(false);
  const [resultadoRotinas, setResultadoRotinas] = useState(null);

  const carregarConfiguracao = useCallback(async () => {
    setLoadingConfig(true);
    try {
      const data = await buscarConfiguracaoSfar();
      setForm(mapConfigToForm(data));
      setMetaAtualizacao({
        atualizadoEm: data?.atualizadoEm || null,
        atualizadoPorNome: data?.atualizadoPorNome || null,
      });
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar as configurações da farmácia."),
        { toastId: "sfar-cfg-load-err" }
      );
    } finally {
      setLoadingConfig(false);
    }
  }, []);

  const carregarFeriados = useCallback(async (ano) => {
    setLoadingFeriados(true);
    try {
      const data = await listarFeriadosSfar(ano);
      setFeriados(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar o calendário de feriados."),
        { toastId: "sfar-feriados-load-err" }
      );
    } finally {
      setLoadingFeriados(false);
    }
  }, []);

  useEffect(() => {
    carregarConfiguracao();
  }, [carregarConfiguracao]);

  useEffect(() => {
    if (abaAtiva === "feriados") {
      carregarFeriados(anoFeriados);
    }
  }, [abaAtiva, anoFeriados, carregarFeriados]);

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    setFormErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handleSalvarConfiguracao = async (event) => {
    event.preventDefault();
    if (savingConfig) return;

    const errors = validateConfiguracaoSfarForm(form);
    if (Object.keys(errors).length > 0) {
      setFormErrors(errors);
      toast.error("Revise os campos destacados antes de salvar.");
      return;
    }

    setSavingConfig(true);
    try {
      const atualizado = await atualizarConfiguracaoSfar(
        buildAtualizarConfiguracaoPayload(form)
      );
      setForm(mapConfigToForm(atualizado));
      setMetaAtualizacao({
        atualizadoEm: atualizado?.atualizadoEm || null,
        atualizadoPorNome: atualizado?.atualizadoPorNome || null,
      });
      toast.success("Configurações operacionais atualizadas com sucesso.");
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível salvar as configurações.")
      );
    } finally {
      setSavingConfig(false);
    }
  };

  const handleRestaurarPadroes = async () => {
    if (savingConfig) return;
    setSavingConfig(true);
    try {
      const restaurado = await restaurarPadroesConfiguracaoSfar();
      setForm(mapConfigToForm(restaurado));
      setFormErrors({});
      setMetaAtualizacao({
        atualizadoEm: restaurado?.atualizadoEm || null,
        atualizadoPorNome: restaurado?.atualizadoPorNome || null,
      });
      setConfirmRestaurarOpen(false);
      toast.success("Parâmetros restaurados para o padrão inicial.");
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível restaurar os parâmetros padrão.")
      );
    } finally {
      setSavingConfig(false);
    }
  };

  const handleIniciarEdicaoFeriado = (row) => {
    setEditandoFeriadoId(row.id);
    setNovoFeriado({
      data: row.data || "",
      dataFim: row.dataFim && row.dataFim !== row.data ? row.dataFim : "",
      descricao: row.descricao || "",
      recorrenteAnual: Boolean(row.recorrenteAnual),
    });
    setFeriadoErrors({});
  };

  const handleCancelarEdicaoFeriado = () => {
    setEditandoFeriadoId(null);
    setNovoFeriado({ data: "", dataFim: "", descricao: "", recorrenteAnual: false });
    setFeriadoErrors({});
  };

  const handleAdicionarFeriado = async (event) => {
    event.preventDefault();
    if (savingFeriado) return;

    const errors = validateFeriadoSfarForm(novoFeriado);
    if (Object.keys(errors).length > 0) {
      setFeriadoErrors(errors);
      return;
    }

    setSavingFeriado(true);
    try {
      const payload = buildCriarFeriadoPayload(novoFeriado);
      if (editandoFeriadoId) {
        await atualizarFeriadoSfar(editandoFeriadoId, payload);
        toast.success("Feriado/recesso atualizado com sucesso.");
      } else {
        await cadastrarFeriadoSfar(payload);
        toast.success("Feriado/recesso cadastrado com sucesso.");
      }
      setEditandoFeriadoId(null);
      setNovoFeriado({ data: "", dataFim: "", descricao: "", recorrenteAnual: false });
      setFeriadoErrors({});
      await carregarFeriados(anoFeriados);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          editandoFeriadoId
            ? "Não foi possível atualizar o feriado."
            : "Não foi possível cadastrar o feriado."
        )
      );
    } finally {
      setSavingFeriado(false);
    }
  };

  const handleConfirmarRemoverFeriado = async () => {
    if (!feriadoRemover || removendoFeriado) return;
    setRemovendoFeriado(true);
    try {
      await removerFeriadoSfar(feriadoRemover.id);
      toast.success("Feriado removido com sucesso.");
      setFeriadoRemover(null);
      await carregarFeriados(anoFeriados);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível remover o feriado.")
      );
    } finally {
      setRemovendoFeriado(false);
    }
  };

  const handleExecutarRotinas = async () => {
    if (executandoRotinas) return;
    setExecutandoRotinas(true);
    try {
      const res = await executarRotinasSfar();
      setResultadoRotinas(res);
      toast.success("Rotinas de vencimentos, alertas e prazos executadas com sucesso.");
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível executar as rotinas operacionais.")
      );
    } finally {
      setExecutandoRotinas(false);
    }
  };

  const feriadosColumns = [
    {
      key: "data",
      label: "Data / Período",
      render: (row) => (
        <strong style={{ color: "var(--sfar-text-primary)" }}>
          {formatPeriodoFeriadoBr(row.data, row.dataFim)}
        </strong>
      ),
    },
    {
      key: "descricao",
      label: "Descrição",
      render: (row) => row.descricao,
    },
    {
      key: "tipo",
      label: "Origem",
      render: (row) =>
        row.nacionalAutomatico ? (
          <StatusBadge tone="info" icon="calendarCheck">
            Nacional automático
          </StatusBadge>
        ) : (
          <StatusBadge tone="primary" icon="calendarPlus">
            Local / Recesso
          </StatusBadge>
        ),
    },
    {
      key: "recorrencia",
      label: "Recorrência",
      render: (row) =>
        row.recorrenteAnual ? "Repete todo ano" : "Período / data pontual",
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) =>
        row.nacionalAutomatico ? (
          <span style={{ fontSize: "0.78rem", color: "var(--sfar-text-muted)" }}>
            Automático
          </span>
        ) : (
          <div className={ui.actionsCell}>
            <button
              type="button"
              className={ui.iconBtn}
              title="Editar feriado ou recesso"
              aria-label={`Editar ${row.descricao}`}
              onClick={() => handleIniciarEdicaoFeriado(row)}
            >
              <SfarIcon name="edit" size={14} />
            </button>
            <button
              type="button"
              className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
              title="Remover feriado local"
              aria-label={`Remover ${row.descricao}`}
              onClick={() => setFeriadoRemover(row)}
            >
              <SfarIcon name="trash" size={14} />
            </button>
          </div>
        ),
    },
  ];

  const tabButtonStyle = (active) => ({
    display: "inline-flex",
    alignItems: "center",
    gap: 8,
    padding: "10px 16px",
    borderRadius: "var(--sfar-radius-md)",
    border: active ? "1px solid var(--sfar-primary)" : "1px solid var(--sfar-border)",
    background: active ? "var(--sfar-primary)" : "var(--sfar-bg-surface)",
    color: active ? "#FFFFFF" : "var(--sfar-text-secondary)",
    fontWeight: 600,
    fontSize: "0.88rem",
    cursor: "pointer",
  });

  const panelStyle = {
    background: "var(--sfar-bg-surface)",
    border: "1px solid var(--sfar-border)",
    borderRadius: "var(--sfar-radius-lg)",
    padding: 24,
    marginBottom: 20,
  };

  return (
    <>
      <PageHeader
        icon="gear"
        title="Configurações da Farmácia (SFAR)"
        subtitle="Gerencie horários de expediente, prazos operacionais, feriados locais/recessos e atualização sob demanda de alertas diretamente pela interface."
      />

      <div style={{ display: "flex", flexWrap: "wrap", gap: 10, marginBottom: 20 }}>
        <button
          type="button"
          style={tabButtonStyle(abaAtiva === "parametros")}
          onClick={() => setAbaAtiva("parametros")}
        >
          <SfarIcon name="clock" size={14} />
          <span>Expediente e Prazos</span>
        </button>
        <button
          type="button"
          style={tabButtonStyle(abaAtiva === "feriados")}
          onClick={() => setAbaAtiva("feriados")}
        >
          <SfarIcon name="calendarCheck" size={14} />
          <span>Feriados e Recessos</span>
        </button>
        <button
          type="button"
          style={tabButtonStyle(abaAtiva === "rotinas")}
          onClick={() => setAbaAtiva("rotinas")}
        >
          <SfarIcon name="arrowsRotate" size={14} />
          <span>Alertas e Rotinas</span>
        </button>
      </div>

      {abaAtiva === "parametros" && (
        <form onSubmit={handleSalvarConfiguracao} noValidate>
          <div style={panelStyle}>
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                flexWrap: "wrap",
                gap: 8,
                marginBottom: 16,
              }}
            >
              <h2 style={{ fontSize: "1rem", fontWeight: 700, margin: 0 }}>
                Horários de Expediente e Montagem de Kits
              </h2>
              {metaAtualizacao.atualizadoEm && (
                <span style={{ fontSize: "0.8rem", color: "var(--sfar-text-muted)" }}>
                  Última atualização: {formatDateTimeLocalBr(metaAtualizacao.atualizadoEm)}
                  {metaAtualizacao.atualizadoPorNome
                    ? ` por ${metaAtualizacao.atualizadoPorNome}`
                    : ""}
                </span>
              )}
            </div>

            {loadingConfig ? (
              <p style={{ color: "var(--sfar-text-muted)" }}>Carregando parâmetros...</p>
            ) : (
              <div className={ui.formGrid}>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cfg-inicio-manha">
                    Início da manhã<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="cfg-inicio-manha"
                    type="time"
                    className={`${ui.formControl} ${formErrors.inicioManha ? ui.formControlError : ""}`}
                    value={form.inicioManha}
                    onChange={(e) => handleFieldChange("inicioManha", e.target.value)}
                  />
                  {formErrors.inicioManha && (
                    <span className={ui.formErrorText}>{formErrors.inicioManha}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cfg-fim-manha">
                    Término da manhã<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="cfg-fim-manha"
                    type="time"
                    className={`${ui.formControl} ${formErrors.fimManha ? ui.formControlError : ""}`}
                    value={form.fimManha}
                    onChange={(e) => handleFieldChange("fimManha", e.target.value)}
                  />
                  {formErrors.fimManha && (
                    <span className={ui.formErrorText}>{formErrors.fimManha}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cfg-inicio-tarde">
                    Início da tarde<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="cfg-inicio-tarde"
                    type="time"
                    className={`${ui.formControl} ${formErrors.inicioTarde ? ui.formControlError : ""}`}
                    value={form.inicioTarde}
                    onChange={(e) => handleFieldChange("inicioTarde", e.target.value)}
                  />
                  {formErrors.inicioTarde && (
                    <span className={ui.formErrorText}>{formErrors.inicioTarde}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cfg-fim-tarde">
                    Término da tarde<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="cfg-fim-tarde"
                    type="time"
                    className={`${ui.formControl} ${formErrors.fimTarde ? ui.formControlError : ""}`}
                    value={form.fimTarde}
                    onChange={(e) => handleFieldChange("fimTarde", e.target.value)}
                  />
                  {formErrors.fimTarde && (
                    <span className={ui.formErrorText}>{formErrors.fimTarde}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cfg-kit-inicio">
                    Início da janela de montagem de kit<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="cfg-kit-inicio"
                    type="time"
                    className={`${ui.formControl} ${formErrors.janelaKitInicio ? ui.formControlError : ""}`}
                    value={form.janelaKitInicio}
                    onChange={(e) => handleFieldChange("janelaKitInicio", e.target.value)}
                  />
                  {formErrors.janelaKitInicio && (
                    <span className={ui.formErrorText}>{formErrors.janelaKitInicio}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cfg-kit-fim">
                    Término da janela de montagem de kit<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="cfg-kit-fim"
                    type="time"
                    className={`${ui.formControl} ${formErrors.janelaKitFim ? ui.formControlError : ""}`}
                    value={form.janelaKitFim}
                    onChange={(e) => handleFieldChange("janelaKitFim", e.target.value)}
                  />
                  {formErrors.janelaKitFim && (
                    <span className={ui.formErrorText}>{formErrors.janelaKitFim}</span>
                  )}
                </div>
              </div>
            )}
          </div>

          <div style={panelStyle}>
            <h2 style={{ fontSize: "1rem", fontWeight: 700, margin: "0 0 16px" }}>
              Prazos Operacionais e Janelas de Alerta
            </h2>

            <div className={ui.formGrid}>
              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-dias-retirada">
                  Prazo de retirada (dias úteis)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-dias-retirada"
                  type="number"
                  min={1}
                  max={30}
                  className={`${ui.formControl} ${formErrors.diasUteisRetirada ? ui.formControlError : ""}`}
                  value={form.diasUteisRetirada}
                  onChange={(e) => handleFieldChange("diasUteisRetirada", e.target.value)}
                />
                {formErrors.diasUteisRetirada && (
                  <span className={ui.formErrorText}>{formErrors.diasUteisRetirada}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-dias-prorrogacao">
                  Prorrogação de retirada (dias úteis)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-dias-prorrogacao"
                  type="number"
                  min={1}
                  max={30}
                  className={`${ui.formControl} ${formErrors.diasUteisProrrogacaoRetirada ? ui.formControlError : ""}`}
                  value={form.diasUteisProrrogacaoRetirada}
                  onChange={(e) =>
                    handleFieldChange("diasUteisProrrogacaoRetirada", e.target.value)
                  }
                />
                {formErrors.diasUteisProrrogacaoRetirada && (
                  <span className={ui.formErrorText}>
                    {formErrors.diasUteisProrrogacaoRetirada}
                  </span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-horas-contingencia">
                  Regularização de contingência (horas úteis)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-horas-contingencia"
                  type="number"
                  min={12}
                  max={240}
                  className={`${ui.formControl} ${formErrors.horasUteisContingencia ? ui.formControlError : ""}`}
                  value={form.horasUteisContingencia}
                  onChange={(e) =>
                    handleFieldChange("horasUteisContingencia", e.target.value)
                  }
                />
                {formErrors.horasUteisContingencia && (
                  <span className={ui.formErrorText}>
                    {formErrors.horasUteisContingencia}
                  </span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-horas-kit">
                  Antecedência mínima de kit cirúrgico (horas)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-horas-kit"
                  type="number"
                  min={1}
                  max={168}
                  className={`${ui.formControl} ${formErrors.horasAntecedenciaKit ? ui.formControlError : ""}`}
                  value={form.horasAntecedenciaKit}
                  onChange={(e) =>
                    handleFieldChange("horasAntecedenciaKit", e.target.value)
                  }
                />
                {formErrors.horasAntecedenciaKit && (
                  <span className={ui.formErrorText}>{formErrors.horasAntecedenciaKit}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-dias-devolucao">
                  Devolução excepcional de kit (dias úteis)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-dias-devolucao"
                  type="number"
                  min={1}
                  max={30}
                  className={`${ui.formControl} ${formErrors.diasUteisDevolucaoKit ? ui.formControlError : ""}`}
                  value={form.diasUteisDevolucaoKit}
                  onChange={(e) =>
                    handleFieldChange("diasUteisDevolucaoKit", e.target.value)
                  }
                />
                {formErrors.diasUteisDevolucaoKit && (
                  <span className={ui.formErrorText}>{formErrors.diasUteisDevolucaoKit}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-dias-vencimento">
                  Janela de alerta de validade (dias)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-dias-vencimento"
                  type="number"
                  min={7}
                  max={365}
                  className={`${ui.formControl} ${formErrors.diasAlertaVencimento ? ui.formControlError : ""}`}
                  value={form.diasAlertaVencimento}
                  onChange={(e) =>
                    handleFieldChange("diasAlertaVencimento", e.target.value)
                  }
                />
                {formErrors.diasAlertaVencimento && (
                  <span className={ui.formErrorText}>{formErrors.diasAlertaVencimento}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="cfg-dias-ocioso">
                  Período para item ocioso no estoque (dias)<span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="cfg-dias-ocioso"
                  type="number"
                  min={15}
                  max={730}
                  className={`${ui.formControl} ${formErrors.diasItemOcioso ? ui.formControlError : ""}`}
                  value={form.diasItemOcioso}
                  onChange={(e) => handleFieldChange("diasItemOcioso", e.target.value)}
                />
                {formErrors.diasItemOcioso && (
                  <span className={ui.formErrorText}>{formErrors.diasItemOcioso}</span>
                )}
              </div>
            </div>

            <div
              style={{
                display: "flex",
                justifyContent: "flex-end",
                gap: 10,
                marginTop: 22,
                paddingTop: 16,
                borderTop: "1px solid var(--sfar-border)",
              }}
            >
              <SfarButton
                type="button"
                variant="secondary"
                icon="rotateLeft"
                onClick={() => setConfirmRestaurarOpen(true)}
                disabled={savingConfig || loadingConfig}
              >
                Restaurar Padrões
              </SfarButton>
              <SfarButton
                type="submit"
                variant="primary"
                icon="check"
                disabled={savingConfig || loadingConfig}
              >
                {savingConfig ? "Salvando..." : "Salvar Configurações"}
              </SfarButton>
            </div>
          </div>
        </form>
      )}

      {abaAtiva === "feriados" && (
        <>
          <div style={panelStyle}>
            <h2 style={{ fontSize: "1rem", fontWeight: 700, margin: "0 0 8px" }}>
              {editandoFeriadoId
                ? "Editar Feriado Local ou Recesso"
                : "Adicionar Feriado Local, Recesso ou Férias"}
            </h2>
            <p style={{ fontSize: "0.86rem", color: "var(--sfar-text-muted)", marginBottom: 16 }}>
              Os feriados nacionais brasileiros (fixos e móveis) já são calculados automaticamente.
              Cadastre ou edite aqui feriados municipais, estaduais, alterações de data (pontos
              facultativos) ou períodos de férias/recesso informando data inicial e final.
            </p>

            <form onSubmit={handleAdicionarFeriado} noValidate>
              <div className={ui.formGrid}>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="feriado-data">
                    Data inicial<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="feriado-data"
                    type="date"
                    className={`${ui.formControl} ${feriadoErrors.data ? ui.formControlError : ""}`}
                    value={novoFeriado.data}
                    onChange={(e) => {
                      setNovoFeriado((prev) => ({ ...prev, data: e.target.value }));
                      setFeriadoErrors((prev) => ({ ...prev, data: undefined }));
                    }}
                  />
                  {feriadoErrors.data && (
                    <span className={ui.formErrorText}>{feriadoErrors.data}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="feriado-data-fim">
                    Data final (opcional — para período/recesso)
                  </label>
                  <input
                    id="feriado-data-fim"
                    type="date"
                    min={novoFeriado.data || undefined}
                    className={`${ui.formControl} ${feriadoErrors.dataFim ? ui.formControlError : ""}`}
                    value={novoFeriado.dataFim}
                    onChange={(e) => {
                      setNovoFeriado((prev) => ({ ...prev, dataFim: e.target.value }));
                      setFeriadoErrors((prev) => ({ ...prev, dataFim: undefined }));
                    }}
                  />
                  {feriadoErrors.dataFim && (
                    <span className={ui.formErrorText}>{feriadoErrors.dataFim}</span>
                  )}
                </div>

                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.formLabel} htmlFor="feriado-descricao">
                    Descrição<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="feriado-descricao"
                    type="text"
                    className={`${ui.formControl} ${feriadoErrors.descricao ? ui.formControlError : ""}`}
                    placeholder="Ex.: São João / Recesso de Final de Ano / Ponto Facultativo adiado"
                    value={novoFeriado.descricao}
                    onChange={(e) => {
                      setNovoFeriado((prev) => ({ ...prev, descricao: e.target.value }));
                      setFeriadoErrors((prev) => ({ ...prev, descricao: undefined }));
                    }}
                  />
                  {feriadoErrors.descricao && (
                    <span className={ui.formErrorText}>{feriadoErrors.descricao}</span>
                  )}
                </div>

                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.checkboxRow}>
                    <input
                      type="checkbox"
                      checked={novoFeriado.recorrenteAnual}
                      onChange={(e) =>
                        setNovoFeriado((prev) => ({
                          ...prev,
                          recorrenteAnual: e.target.checked,
                        }))
                      }
                    />
                    <span>Repete todos os anos nesta mesma data/período</span>
                  </label>
                </div>
              </div>

              <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, marginTop: 14 }}>
                {editandoFeriadoId && (
                  <SfarButton
                    type="button"
                    variant="secondary"
                    icon="close"
                    onClick={handleCancelarEdicaoFeriado}
                    disabled={savingFeriado}
                  >
                    Cancelar Edição
                  </SfarButton>
                )}
                <SfarButton
                  type="submit"
                  variant="primary"
                  icon={editandoFeriadoId ? "check" : "plus"}
                  disabled={savingFeriado}
                >
                  {savingFeriado
                    ? "Salvando..."
                    : editandoFeriadoId
                      ? "Salvar Alterações"
                      : "Adicionar Feriado / Recesso"}
                </SfarButton>
              </div>
            </form>
          </div>

          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              marginBottom: 12,
              flexWrap: "wrap",
              gap: 10,
            }}
          >
            <h2 style={{ fontSize: "1rem", fontWeight: 700, margin: 0 }}>
              Calendário de Feriados ({anoFeriados})
            </h2>
            <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
              <SfarButton
                type="button"
                variant="secondary"
                icon="chevronLeft"
                onClick={() => setAnoFeriados((a) => a - 1)}
              >
                {anoFeriados - 1}
              </SfarButton>
              <SfarButton
                type="button"
                variant="secondary"
                icon="chevronRight"
                onClick={() => setAnoFeriados((a) => a + 1)}
              >
                {anoFeriados + 1}
              </SfarButton>
            </div>
          </div>

          <DataTable
            columns={feriadosColumns}
            data={feriados}
            emptyIcon="calendarCheck"
            emptyTitle={loadingFeriados ? "Carregando calendário..." : "Nenhum feriado listado"}
            emptyDescription="Adicione feriados locais ou recessos para ajustar o cálculo automático de dias úteis."
            footerText={`${feriados.length} feriado(s) considerados no ano ${anoFeriados}`}
          />
        </>
      )}

      {abaAtiva === "rotinas" && (
        <div style={panelStyle}>
          <h2 style={{ fontSize: "1rem", fontWeight: 700, margin: "0 0 8px" }}>
            Atualização Sob Demanda de Vencimentos, Alertas e Prazos
          </h2>
          <p style={{ fontSize: "0.88rem", color: "var(--sfar-text-muted)", marginBottom: 18 }}>
            O sistema executa estas verificações automaticamente todos os dias, mas você pode
            dispará-las manualmente a qualquer momento antes de fechar relatórios ou conferências.
            A operação é segura e não duplica notificações já abertas.
          </p>

          <SfarButton
            type="button"
            variant="primary"
            icon="arrowsRotate"
            onClick={handleExecutarRotinas}
            disabled={executandoRotinas}
          >
            {executandoRotinas
              ? "Processando rotinas..."
              : "Atualizar vencimentos, alertas e prazos agora"}
          </SfarButton>

          {resultadoRotinas && (
            <div style={{ marginTop: 22 }}>
              <p style={{ fontSize: "0.82rem", color: "var(--sfar-text-muted)", marginBottom: 12 }}>
                Última execução manual em {formatDateTimeLocalBr(resultadoRotinas.executadoEm)}:
              </p>
              <div className={ui.kpiGrid}>
                <KpiCard
                  label="Lotes marcados vencidos"
                  value={resultadoRotinas.lotesMarcadosVencidos}
                  icon="calendarXmark"
                  tone="danger"
                />
                <KpiCard
                  label="Lotes próximos do vencimento"
                  value={resultadoRotinas.alertasValidadeGerados}
                  icon="clock"
                  tone="warning"
                />
                <KpiCard
                  label="Produtos abaixo do mínimo"
                  value={resultadoRotinas.alertasEstoqueBaixoGerados}
                  icon="warning"
                  tone="purple"
                />
                <KpiCard
                  label="Solicitações expiradas (não retiradas)"
                  value={resultadoRotinas.solicitacoesExpiradas}
                  icon="ban"
                  tone="info"
                />
                <KpiCard
                  label="Kits com devolução atrasada"
                  value={resultadoRotinas.kitsAtrasadosNotificados}
                  icon="kitMedical"
                  tone="warning"
                />
                <KpiCard
                  label="Contingências vencidas"
                  value={resultadoRotinas.contingenciasVencidasNotificadas}
                  icon="bolt"
                  tone="danger"
                />
              </div>
            </div>
          )}
        </div>
      )}

      <ConfirmModal
        open={confirmRestaurarOpen}
        title="Restaurar Padrões Iniciais"
        description="Deseja restaurar todos os horários de expediente, prazos operacionais e janelas de alerta para os valores iniciais padrão?"
        confirmLabel="Restaurar"
        danger={false}
        isSubmitting={savingConfig}
        onConfirm={handleRestaurarPadroes}
        onClose={() => setConfirmRestaurarOpen(false)}
      />

      <ConfirmModal
        open={Boolean(feriadoRemover)}
        title="Remover Feriado / Recesso"
        description={`Deseja remover "${feriadoRemover?.descricao}" (${formatPeriodoFeriadoBr(feriadoRemover?.data, feriadoRemover?.dataFim)}) do calendário de dias úteis da farmácia?`}
        confirmLabel="Remover"
        danger={true}
        isSubmitting={removendoFeriado}
        onConfirm={handleConfirmarRemoverFeriado}
        onClose={() => setFeriadoRemover(null)}
      />
    </>
  );
}

export default ConfiguracoesSfarManager;
