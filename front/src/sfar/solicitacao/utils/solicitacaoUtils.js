export const STATUS_SOLICITACAO_META = {
  ABERTA: { label: "Aberta (Aguardando Análise)", tone: "info", icon: "clock" },
  EM_ANALISE: { label: "Em Análise", tone: "warning", icon: "search" },
  DISPONIVEL_PARA_RETIRADA: { label: "Disponível para Retirada", tone: "success", icon: "boxOpen" },
  ATENDIDA_PARCIALMENTE: { label: "Atendida Parcialmente", tone: "warning", icon: "circleHalf" },
  AGUARDANDO_DEVOLUCAO_KIT: { label: "Aguardando Devolução do Kit", tone: "purple", icon: "rotateLeft" },
  CONFERENCIA_KIT: { label: "Em Conferência (Kit)", tone: "info", icon: "clipboardCheck" },
  CONCLUIDA: { label: "Concluída", tone: "success", icon: "circleCheck" },
  CANCELADA: { label: "Cancelada", tone: "danger", icon: "ban" },
  VENCIDA_NAO_RETIRADA: { label: "Vencida (Não Retirada)", tone: "neutral", icon: "calendarXmark" },
};

export const CATEGORIA_SOLICITACAO_META = {
  GERAL: { label: "Geral", tone: "info", icon: "clipboardList" },
  MEDICAMENTOS_CONTROLADOS: { label: "Controlados", tone: "purple", icon: "shield" },
  KIT_CIRURGICO: { label: "Kit Cirúrgico", tone: "warning", icon: "kitMedical" },
};

export function formatDateBr(isoDate) {
  if (!isoDate || typeof isoDate !== "string") return "—";
  const match = isoDate.match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!match) return isoDate;
  return `${match[3]}/${match[2]}/${match[1]}`;
}

export function formatDateTimeBr(isoDateTime) {
  if (!isoDateTime || typeof isoDateTime !== "string") return "—";
  const match = isoDateTime.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/);
  if (!match) return isoDateTime;
  return `${match[3]}/${match[2]}/${match[1]} às ${match[4]}:${match[5]}`;
}

export function validateNovaSolicitacaoForm(itens = []) {
  const errors = {};
  if (!Array.isArray(itens) || itens.length === 0) {
    errors.itens = "Adicione ao menos um item ao carrinho da solicitação.";
    return errors;
  }

  const ids = new Set();
  for (const item of itens) {
    const prodId = Number(item.produtoId);
    const qtd = Number(item.quantidadeSolicitada);
    if (!prodId || prodId <= 0) {
      errors.itens = "Selecione um produto válido para todos os itens.";
      return errors;
    }
    if (ids.has(prodId)) {
      errors.itens = "Não inclua o mesmo produto mais de uma vez na solicitação.";
      return errors;
    }
    ids.add(prodId);
    if (!Number.isInteger(qtd) || qtd <= 0) {
      errors.itens = "Todas as quantidades solicitadas devem ser inteiras e maiores que zero.";
      return errors;
    }
  }
  return errors;
}

export function buildAbrirSolicitacaoGeralPayload({
  animalId,
  itens = [],
  observacoesMedico,
  justificativaForaExpediente,
  justificativaReservaPessoal,
}) {
  return {
    animalId: animalId ? Number(animalId) : null,
    itens: itens.map((item) => ({
      produtoId: Number(item.produtoId),
      quantidadeSolicitada: Number(item.quantidadeSolicitada),
      observacao: String(item.observacao || "").trim() || null,
    })),
    observacoesMedico: String(observacoesMedico || "").trim() || null,
    justificativaForaExpediente: String(justificativaForaExpediente || "").trim() || null,
    justificativaReservaPessoal: String(justificativaReservaPessoal || "").trim() || null,
  };
}

export function validateDispensacaoForm(itens = [], selecoes = {}) {
  const erros = [];
  const dispensacoes = [];

  for (const item of itens) {
    const sel = selecoes[item.id];
    if (!sel || !sel.quantidade || Number(sel.quantidade) <= 0) {
      continue;
    }
    const qtd = Number(sel.quantidade);
    const loteId = Number(sel.loteId);
    if (!Number.isInteger(qtd) || qtd <= 0) {
      erros.push(`Quantidade inválida para ${item.produtoNome}.`);
      continue;
    }
    if (qtd > Number(item.quantidadeRestante)) {
      erros.push(
        `Quantidade de ${item.produtoNome} excede o restante solicitado (${item.quantidadeRestante}).`
      );
      continue;
    }
    if (!loteId || loteId <= 0) {
      erros.push(`Selecione o lote para dispensar ${item.produtoNome}.`);
      continue;
    }
    if (item.exigeReceituario && !String(sel.numeroReceituario || "").trim()) {
      erros.push(`Informe o número do receituário para ${item.produtoNome}.`);
      continue;
    }
    dispensacoes.push({
      itemSolicitacaoId: Number(item.id),
      loteId,
      quantidadeDispensada: qtd,
      numeroReceituario: String(sel.numeroReceituario || "").trim() || null,
    });
  }

  if (erros.length === 0 && dispensacoes.length === 0) {
    erros.push("Informe lote e quantidade de ao menos um item para dispensar.");
  }

  return { erros, dispensacoes };
}

export function validateMotivoObrigatorio(texto, campo = "Motivo") {
  if (!String(texto || "").trim()) {
    return `${campo} é obrigatório.`;
  }
  return null;
}

export function extractApiErrorMessage(error, fallbackMessage) {
  const data = error?.response?.data;
  if (typeof data === "string" && data.trim()) return data.trim();
  if (data?.message && typeof data.message === "string") return data.message;
  if (data?.errors && typeof data.errors === "object") {
    const first = Object.values(data.errors).find((v) => typeof v === "string" && v.trim());
    if (first) return first;
  }
  return fallbackMessage;
}
