export const STATUS_SOLICITACAO_META = {
  ABERTA: { label: "Aberta (Aguardando Análise)", tone: "info", icon: "clock" },
  EM_ANALISE: { label: "Em Análise", tone: "warning", icon: "search" },
  DISPONIVEL_PARA_RETIRADA: { label: "Disponível para Retirada", tone: "success", icon: "boxOpen" },
  ATENDIDA_PARCIALMENTE: { label: "Atendida Parcialmente", tone: "warning", icon: "circleHalf" },
  AGUARDANDO_DEVOLUCAO_KIT: { label: "Aguardando Devolução do Kit", tone: "purple", icon: "rotateLeft" },
  CONFERENCIA_KIT: { label: "Em Conferência (Devolução)", tone: "info", icon: "clipboardCheck" },
  CONCLUIDA: { label: "Concluída", tone: "success", icon: "circleCheck" },
  CANCELADA: { label: "Cancelada", tone: "danger", icon: "ban" },
  VENCIDA_NAO_RETIRADA: { label: "Vencida (Não Retirada)", tone: "neutral", icon: "calendarXmark" },
};

export const CATEGORIA_SOLICITACAO_META = {
  GERAL: { label: "Geral", tone: "info", icon: "clipboardList" },
  MEDICAMENTOS_CONTROLADOS: { label: "Controlados", tone: "purple", icon: "shield" },
  KIT_CIRURGICO: { label: "Kit Cirúrgico", tone: "warning", icon: "kitMedical" },
};

export const DESTINACAO_ITEM_META = {
  BAIXA_USO: { label: "Baixa por Uso no Procedimento", tone: "info", exigeJustificativa: false },
  RETORNO_ESTOQUE: { label: "Retorno / Reintegração ao Estoque", tone: "success", exigeJustificativa: false },
  DESCARTE_AVARIA: { label: "Descarte por Avaria / Contaminação", tone: "danger", exigeJustificativa: true },
  DESCARTE_VALIDADE: { label: "Descarte por Validade", tone: "warning", exigeJustificativa: true },
  EXTRAVIO_PERDA: { label: "Extravio ou Perda", tone: "danger", exigeJustificativa: true },
};

export const MOTIVOS_CONTINGENCIA = [
  "Urgência assistencial",
  "Emergência cirúrgica",
  "Indisponibilidade temporária do sistema",
  "Atendimento fora do horário regular",
];

export const SETORES_HVU = [
  "Ambulatório",
  "Anestesiologia",
  "Centro Cirúrgico",
  "Clínica Médica de Pequenos Animais",
  "Clínica Médica de Grandes Animais",
  "Clínica de Animais Silvestres",
  "Diagnóstico por Imagem",
  "Emergência",
  "Internação",
  "Laboratório Clínico",
  "Reabilitação",
];

export const OUTRO_SETOR_VALUE = "__OUTRO__";

export function parseQtdSolicitacao(valor) {
  if (valor === null || valor === undefined || String(valor).trim() === "") {
    return NaN;
  }
  return Number(String(valor).trim().replace(",", "."));
}

export function formatQtdSolicitacao(valor) {
  const num = Number(valor ?? 0);
  if (!Number.isFinite(num)) return "0";
  if (Number.isInteger(num)) return String(num);
  return num.toLocaleString("pt-BR", {
    minimumFractionDigits: 0,
    maximumFractionDigits: 3,
  });
}

export function getUnidadeConsumoProduto(produto) {
  if (!produto) return "";
  if (produto.fracionavel && produto.unidadeConteudo) {
    return produto.unidadeConteudo;
  }
  return produto.unidadeMedida || "";
}

export function formatLoteOptionLabel(lote) {
  if (!lote) return "";
  const val = formatDateBr(lote.dataValidade);
  const cap = Number(lote.conteudoPorUnidade ?? 0);
  if (cap > 0) {
    const un = lote.unidadeConteudo || "mL";
    const total = formatQtdSolicitacao(lote.saldoTotalConteudo ?? 0);
    const aberto = Number(lote.conteudoAbertoAtual ?? 0);
    const fechados = Number(lote.quantidadeAtual ?? 0);
    const detalhe =
      aberto > 0
        ? `1 aberto (${formatQtdSolicitacao(aberto)} ${un}) + ${fechados} fechado(s) de ${formatQtdSolicitacao(cap)} ${un}`
        : `${fechados} fechado(s) de ${formatQtdSolicitacao(cap)} ${un}`;
    return `${lote.numeroLote} · Disp.: ${total} ${un} (${detalhe}) · Val.: ${val}`;
  }
  return `${lote.numeroLote} · Saldo: ${formatQtdSolicitacao(lote.quantidadeAtual)} · Val.: ${val}`;
}

export function resolverSetorFinal(setorSelecionado, setorOutro = "") {
  if (setorSelecionado === OUTRO_SETOR_VALUE) {
    const custom = String(setorOutro || "").trim();
    return custom || null;
  }
  const val = String(setorSelecionado || "").trim();
  return val || null;
}

export function mergeSetoresSugestoes(dinamicos = []) {
  const mapa = new Map();
  [...SETORES_HVU, ...(Array.isArray(dinamicos) ? dinamicos : [])].forEach((s) => {
    const limpo = String(s || "").trim();
    if (!limpo) return;
    const chave = limpo.toLowerCase();
    if (!mapa.has(chave)) {
      mapa.set(chave, limpo);
    }
  });
  return Array.from(mapa.values()).sort((a, b) => a.localeCompare(b, "pt-BR"));
}

export const TIPOS_DEVOLUCAO = [
  { value: "SOBRA_KIT_CIRURGICO", label: "Devolução de Kit Cirúrgico (pós-procedimento)" },
  { value: "DEVOLUCAO_MATERIAIS", label: "Devolução de Medicamentos / Materiais não utilizados" },
  { value: "AVARIA_OU_VALIDADE", label: "Devolução por Avaria ou Validade" },
];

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

export function getDataLocalInput(diasOffset = 0) {
  const d = new Date();
  d.setDate(d.getDate() + diasOffset);
  const yyyy = d.getFullYear();
  const mm = String(d.getMonth() + 1).padStart(2, "0");
  const dd = String(d.getDate()).padStart(2, "0");
  return `${yyyy}-${mm}-${dd}`;
}

export function getDataHoraLocalInput(date = new Date()) {
  const yyyy = date.getFullYear();
  const mm = String(date.getMonth() + 1).padStart(2, "0");
  const dd = String(date.getDate()).padStart(2, "0");
  const hh = String(date.getHours()).padStart(2, "0");
  const min = String(date.getMinutes()).padStart(2, "0");
  return `${yyyy}-${mm}-${dd}T${hh}:${min}`;
}

export function buildPacienteAvulsoDadosPayload(dados) {
  if (!dados || typeof dados !== "object") return null;
  const trimOrNull = (v) => {
    const s = String(v ?? "").trim();
    return s || null;
  };
  const pesoNum =
    dados.peso !== undefined && dados.peso !== null && String(dados.peso).trim() !== ""
      ? Number(String(dados.peso).replace(",", "."))
      : null;
  const limpo = {
    nome: trimOrNull(dados.nome),
    codigoProntuario: trimOrNull(dados.codigoProntuario),
    especie: trimOrNull(dados.especie),
    raca: trimOrNull(dados.raca),
    peso: Number.isFinite(pesoNum) && pesoNum > 0 ? pesoNum : null,
    sexo: trimOrNull(dados.sexo),
    dataNascimento: trimOrNull(dados.dataNascimento),
    tipo: trimOrNull(dados.tipo),
    alergias: trimOrNull(dados.alergias),
    observacoes: trimOrNull(dados.observacoes),
  };
  const temAlgum = Object.values(limpo).some((v) => v !== null);
  return temAlgum ? limpo : null;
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
    const qtd = parseQtdSolicitacao(item.quantidadeSolicitada);
    const fracionavel = Boolean(item.fracionavel);
    if (!prodId || prodId <= 0) {
      errors.itens = "Selecione um produto válido para todos os itens.";
      return errors;
    }
    if (ids.has(prodId)) {
      errors.itens = "Não inclua o mesmo produto mais de uma vez na solicitação.";
      return errors;
    }
    ids.add(prodId);
    if (!Number.isFinite(qtd) || qtd <= 0) {
      errors.itens = "Todas as quantidades solicitadas devem ser maiores que zero.";
      return errors;
    }
    if (!fracionavel && !Number.isInteger(qtd)) {
      errors.itens = "Itens não fracionáveis exigem quantidades inteiras e maiores que zero.";
      return errors;
    }
  }
  return errors;
}

export function validateContingenciaForm({ motivoContingencia, justificativaContingencia, itens = [] }) {
  const errors = validateNovaSolicitacaoForm(itens);
  if (!String(motivoContingencia || "").trim()) {
    errors.motivoContingencia = "Selecione ou informe o motivo da contingência.";
  }
  if (!String(justificativaContingencia || "").trim()) {
    errors.justificativaContingencia = "A justificativa detalhada é obrigatória.";
  }
  return errors;
}

export function validateKitCirurgicoForm({
  dataProcedimento,
  horaProcedimento,
  urgenciaKit,
  justificativaUrgenciaKit,
  itens = [],
  agora = new Date(),
}) {
  const errors = validateNovaSolicitacaoForm(itens);
  if (!dataProcedimento || !horaProcedimento) {
    errors.dataProcedimento = "Informe a data e o horário do procedimento cirúrgico.";
    return { errors, exigeUrgencia: false, dataProcedimentoIso: null };
  }

  const dataProcedimentoIso = `${dataProcedimento}T${horaProcedimento}:00`;
  const [ano, mes, dia] = dataProcedimento.split("-").map(Number);
  const [hora, min] = horaProcedimento.split(":").map(Number);
  const alvo = new Date(ano, mes - 1, dia, hora, min, 0);
  const diffHoras = (alvo.getTime() - agora.getTime()) / (1000 * 60 * 60);

  if (diffHoras <= 0) {
    errors.dataProcedimento = "A data e o horário do procedimento não podem estar no passado.";
    return { errors, exigeUrgencia: false, dataProcedimentoIso };
  }

  const exigeUrgencia = diffHoras < 24;
  if ((exigeUrgencia || urgenciaKit) && !String(justificativaUrgenciaKit || "").trim()) {
    errors.justificativaUrgenciaKit =
      "Informe a justificativa de urgência para solicitação de kit com menos de 24 horas de antecedência.";
  }

  return { errors, exigeUrgencia, dataProcedimentoIso };
}

export function validateConferenciaDevolucaoForm(linhas = []) {
  const erros = [];
  const itens = [];
  if (!Array.isArray(linhas) || linhas.length === 0) {
    return { erros: ["Adicione ao menos uma linha de conferência."], itens: [] };
  }

  for (const linha of linhas) {
    const qtd = parseQtdSolicitacao(linha.quantidade);
    const fracionavel = Boolean(linha.fracionavel);
    if (!Number.isFinite(qtd) || qtd <= 0) {
      erros.push(`Informe quantidade maior que zero para ${linha.produtoNome}.`);
      continue;
    }
    if (!fracionavel && !Number.isInteger(qtd)) {
      erros.push(`Informe quantidade inteira maior que zero para ${linha.produtoNome}.`);
      continue;
    }
    const meta = DESTINACAO_ITEM_META[linha.destinacao];
    if (!meta) {
      erros.push(`Selecione a destinação para ${linha.produtoNome}.`);
      continue;
    }
    if (meta.exigeJustificativa && !String(linha.justificativa || "").trim()) {
      erros.push(`Informe a justificativa para ${linha.produtoNome} (${meta.label}).`);
      continue;
    }
    if (
      linha.destinacao === "BAIXA_USO" &&
      linha.exigeReceituario &&
      !String(linha.numeroReceituario || "").trim()
    ) {
      erros.push(`Informe o número do receituário para baixa de uso de ${linha.produtoNome}.`);
      continue;
    }
    itens.push({
      itemSolicitacaoId: Number(linha.itemSolicitacaoId),
      loteId: Number(linha.loteId),
      destinacao: linha.destinacao,
      quantidade: qtd,
      numeroReceituario: String(linha.numeroReceituario || "").trim() || null,
      justificativa: String(linha.justificativa || "").trim() || null,
      observacao: String(linha.observacao || "").trim() || null,
    });
  }

  return { erros, itens };
}

export function buildAbrirSolicitacaoGeralPayload({
  animalId,
  pacienteAvulso,
  pacienteAvulsoDados,
  setor,
  itens = [],
  observacoesMedico,
  justificativaForaExpediente,
  justificativaReservaPessoal,
}) {
  const animalIdNum = animalId ? Number(animalId) : null;
  const dadosAvulso = animalIdNum ? null : buildPacienteAvulsoDadosPayload(pacienteAvulsoDados);
  return {
    animalId: animalIdNum,
    pacienteAvulso: animalIdNum ? null : String(pacienteAvulso || "").trim() || null,
    pacienteAvulsoDados: dadosAvulso,
    setor: String(setor || "").trim() || null,
    itens: itens.map((item) => ({
      produtoId: Number(item.produtoId),
      quantidadeSolicitada: parseQtdSolicitacao(item.quantidadeSolicitada),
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
    const qtd = sel ? parseQtdSolicitacao(sel.quantidade) : NaN;
    if (!sel || sel.quantidade === "" || sel.quantidade === null || sel.quantidade === undefined || qtd === 0) {
      continue;
    }
    const loteId = Number(sel.loteId);
    const fracionavel = Boolean(item.fracionavel);
    if (!Number.isFinite(qtd) || qtd <= 0) {
      erros.push(`Quantidade inválida para ${item.produtoNome}.`);
      continue;
    }
    if (!fracionavel && !Number.isInteger(qtd)) {
      erros.push(`Quantidade inteira obrigatória para ${item.produtoNome}.`);
      continue;
    }
    if (qtd > Number(item.quantidadeRestante) + 0.0001) {
      erros.push(
        `Quantidade de ${item.produtoNome} excede o restante solicitado (${formatQtdSolicitacao(item.quantidadeRestante)}).`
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
