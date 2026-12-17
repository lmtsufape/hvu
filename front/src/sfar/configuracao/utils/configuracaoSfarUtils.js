import { extractApiErrorMessage } from "../../farmaceutico/utils/farmaceuticoUtils.js";

export { extractApiErrorMessage };

export function normalizeTimeInput(value, fallback = "07:30") {
  if (!value || typeof value !== "string") {
    return fallback;
  }
  const match = value.trim().match(/^(\d{2}):(\d{2})/);
  return match ? `${match[1]}:${match[2]}` : fallback;
}

export function formatHoraPtBr(value, fallback = "") {
  const hm = normalizeTimeInput(value, "");
  if (!hm) return fallback;
  return hm.replace(":", "h");
}

export function formatDateLocalBr(isoDate) {
  if (!isoDate || typeof isoDate !== "string") return "—";
  const match = isoDate.match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!match) return isoDate;
  return `${match[3]}/${match[2]}/${match[1]}`;
}

export function formatDateTimeLocalBr(isoDateTime) {
  if (!isoDateTime || typeof isoDateTime !== "string") return "—";
  const match = isoDateTime.match(/^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/);
  if (!match) return isoDateTime;
  return `${match[3]}/${match[2]}/${match[1]} às ${match[4]}:${match[5]}`;
}

export function getAnoAtualLocal() {
  return new Date().getFullYear();
}

function toMinutes(hm) {
  const match = String(hm || "").match(/^(\d{2}):(\d{2})$/);
  if (!match) return null;
  return Number(match[1]) * 60 + Number(match[2]);
}

export function validateConfiguracaoSfarForm(values) {
  const errors = {};
  const inicioManha = toMinutes(normalizeTimeInput(values?.inicioManha, ""));
  const fimManha = toMinutes(normalizeTimeInput(values?.fimManha, ""));
  const inicioTarde = toMinutes(normalizeTimeInput(values?.inicioTarde, ""));
  const fimTarde = toMinutes(normalizeTimeInput(values?.fimTarde, ""));
  const janelaKitInicio = toMinutes(normalizeTimeInput(values?.janelaKitInicio, ""));
  const janelaKitFim = toMinutes(normalizeTimeInput(values?.janelaKitFim, ""));

  if (inicioManha === null) errors.inicioManha = "Informe o início da manhã.";
  if (fimManha === null) errors.fimManha = "Informe o término da manhã.";
  if (inicioTarde === null) errors.inicioTarde = "Informe o início da tarde.";
  if (fimTarde === null) errors.fimTarde = "Informe o término da tarde.";
  if (janelaKitInicio === null) errors.janelaKitInicio = "Informe o início da janela de kit.";
  if (janelaKitFim === null) errors.janelaKitFim = "Informe o término da janela de kit.";

  if (inicioManha !== null && fimManha !== null && inicioManha >= fimManha) {
    errors.fimManha = "O término da manhã deve ser posterior ao início.";
  }
  if (fimManha !== null && inicioTarde !== null && fimManha > inicioTarde) {
    errors.inicioTarde = "O início da tarde não pode ser anterior ao término da manhã.";
  }
  if (inicioTarde !== null && fimTarde !== null && inicioTarde >= fimTarde) {
    errors.fimTarde = "O término da tarde deve ser posterior ao início.";
  }
  if (janelaKitInicio !== null && janelaKitFim !== null && janelaKitInicio >= janelaKitFim) {
    errors.janelaKitFim = "O término da janela de kit deve ser posterior ao início.";
  }
  if (
    inicioManha !== null &&
    fimTarde !== null &&
    janelaKitInicio !== null &&
    janelaKitFim !== null &&
    (janelaKitInicio < inicioManha || janelaKitFim > fimTarde)
  ) {
    errors.janelaKitInicio = "A janela de kit deve ficar dentro do horário de expediente.";
  }

  const checkInt = (field, min, max, label) => {
    const n = Number(values?.[field]);
    if (!Number.isInteger(n) || n < min || n > max) {
      errors[field] = `${label} deve ser um número inteiro entre ${min} e ${max}.`;
    }
  };

  checkInt("diasUteisRetirada", 1, 30, "Prazo de retirada");
  checkInt("diasUteisProrrogacaoRetirada", 1, 30, "Prorrogação de retirada");
  checkInt("horasUteisContingencia", 12, 240, "Regularização de contingência");
  checkInt("horasAntecedenciaKit", 1, 168, "Antecedência de kit cirúrgico");
  checkInt("diasUteisDevolucaoKit", 1, 30, "Devolução excepcional de kit");
  checkInt("diasAlertaVencimento", 7, 365, "Alerta de vencimento");
  checkInt("diasItemOcioso", 15, 730, "Período de item ocioso");

  return errors;
}

export function buildAtualizarConfiguracaoPayload(values) {
  return {
    inicioManha: normalizeTimeInput(values?.inicioManha, "07:30"),
    fimManha: normalizeTimeInput(values?.fimManha, "12:00"),
    inicioTarde: normalizeTimeInput(values?.inicioTarde, "13:00"),
    fimTarde: normalizeTimeInput(values?.fimTarde, "16:30"),
    janelaKitInicio: normalizeTimeInput(values?.janelaKitInicio, "08:30"),
    janelaKitFim: normalizeTimeInput(values?.janelaKitFim, "15:00"),
    diasUteisRetirada: Number(values?.diasUteisRetirada),
    diasUteisProrrogacaoRetirada: Number(values?.diasUteisProrrogacaoRetirada),
    horasUteisContingencia: Number(values?.horasUteisContingencia),
    horasAntecedenciaKit: Number(values?.horasAntecedenciaKit),
    diasUteisDevolucaoKit: Number(values?.diasUteisDevolucaoKit),
    diasAlertaVencimento: Number(values?.diasAlertaVencimento),
    diasItemOcioso: Number(values?.diasItemOcioso),
  };
}

export function formatPeriodoFeriadoBr(data, dataFim) {
  const inicio = formatDateLocalBr(data);
  if (!dataFim || dataFim === data) {
    return inicio;
  }
  return `${inicio} a ${formatDateLocalBr(dataFim)}`;
}

export function validateFeriadoSfarForm(values) {
  const errors = {};
  const data = String(values?.data || "").trim();
  const dataFim = String(values?.dataFim || "").trim();
  const descricao = String(values?.descricao || "").trim();

  if (!data || !/^\d{4}-\d{2}-\d{2}$/.test(data)) {
    errors.data = "Informe uma data inicial válida.";
  }
  if (dataFim) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dataFim)) {
      errors.dataFim = "Informe uma data final válida.";
    } else if (data && dataFim < data) {
      errors.dataFim = "A data final não pode ser anterior à data inicial.";
    }
  }
  if (!descricao) {
    errors.descricao = "Informe a descrição do feriado ou recesso.";
  } else if (descricao.length > 160) {
    errors.descricao = "A descrição deve ter no máximo 160 caracteres.";
  }
  return errors;
}

export function buildCriarFeriadoPayload(values) {
  const data = String(values?.data || "").trim();
  const dataFimRaw = String(values?.dataFim || "").trim();
  return {
    data,
    dataFim: dataFimRaw || data,
    descricao: String(values?.descricao || "").trim(),
    recorrenteAnual: Boolean(values?.recorrenteAnual),
  };
}
