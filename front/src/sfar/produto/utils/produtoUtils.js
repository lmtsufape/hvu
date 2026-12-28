const CATEGORIAS_PADRAO_PRODUTO = [
  "Medicamento",
  "Material Hospitalar",
  "Insumo Cirúrgico",
  "Solução",
  "Antisséptico",
];

const UNIDADES_PADRAO_PRODUTO = [
  "UN",
  "CX",
  "FR",
  "AMP",
  "COMP",
  "ML",
  "G",
  "PCT",
];

const UNIDADES_CONTEUDO_PADRAO = ["mL", "mg", "g", "UI", "gotas"];

function mergeOpcoesTexto(padroes = [], existentes = []) {
  const mapa = new Map();
  [...padroes, ...existentes].forEach((valor) => {
    const limpo = String(valor || "").trim();
    if (!limpo) return;
    const chave = limpo.toLowerCase();
    if (!mapa.has(chave)) {
      mapa.set(chave, limpo);
    }
  });
  return Array.from(mapa.values()).sort((a, b) => a.localeCompare(b, "pt-BR"));
}

function parseValorUnitario(valor) {
  if (valor === null || valor === undefined || valor === "") {
    return NaN;
  }
  if (typeof valor === "number") {
    return valor;
  }
  const normalized = String(valor).trim().replace(",", ".");
  if (normalized === "") {
    return NaN;
  }
  return Number(normalized);
}

function parseDecimalOpcional(valor) {
  if (valor === null || valor === undefined || String(valor).trim() === "") {
    return null;
  }
  const parsed = parseValorUnitario(valor);
  return Number.isFinite(parsed) ? parsed : NaN;
}

function parseInteiroOpcional(valor) {
  if (valor === null || valor === undefined || String(valor).trim() === "") {
    return null;
  }
  const parsed = Number(valor);
  return Number.isInteger(parsed) ? parsed : NaN;
}

function formatQuantidadeSfar(valor) {
  const num = Number(valor);
  if (!Number.isFinite(num)) return "0";
  if (Number.isInteger(num)) return String(num);
  return num.toLocaleString("pt-BR", {
    minimumFractionDigits: 0,
    maximumFractionDigits: 3,
  });
}

function validateProdutoForm(produto) {
  const errors = {};

  if (!produto?.codigo || !String(produto.codigo).trim()) {
    errors.codigo = "Código é obrigatório";
  } else if (String(produto.codigo).trim().length > 255) {
    errors.codigo = "Código deve ter no máximo 255 caracteres";
  }

  if (!produto?.nome || !String(produto.nome).trim()) {
    errors.nome = "Nome é obrigatório";
  } else if (String(produto.nome).trim().length > 255) {
    errors.nome = "Nome deve ter no máximo 255 caracteres";
  }

  if (!produto?.categoria || !String(produto.categoria).trim()) {
    errors.categoria = "Categoria é obrigatória";
  } else if (String(produto.categoria).trim().length > 255) {
    errors.categoria = "Categoria deve ter no máximo 255 caracteres";
  }

  if (!produto?.unidadeMedida || !String(produto.unidadeMedida).trim()) {
    errors.unidadeMedida = "Unidade de medida é obrigatória";
  } else if (String(produto.unidadeMedida).trim().length > 255) {
    errors.unidadeMedida = "Unidade de medida deve ter no máximo 255 caracteres";
  }

  const valorNumerico = parseValorUnitario(produto?.valorUnitario);
  if (Number.isNaN(valorNumerico)) {
    errors.valorUnitario = "Valor unitário é obrigatório";
  } else if (valorNumerico < 0) {
    errors.valorUnitario = "Valor unitário deve ser maior ou igual a zero";
  }

  const estoqueMinimo = parseInteiroOpcional(
    produto?.estoqueMinimo === "" || produto?.estoqueMinimo === undefined
      ? 0
      : produto.estoqueMinimo
  );
  if (estoqueMinimo === null || Number.isNaN(estoqueMinimo) || estoqueMinimo < 0) {
    errors.estoqueMinimo = "Estoque mínimo deve ser um número inteiro maior ou igual a zero";
  }

  const estoqueMaximo = parseInteiroOpcional(produto?.estoqueMaximo);
  if (Number.isNaN(estoqueMaximo) || (estoqueMaximo !== null && estoqueMaximo < 0)) {
    errors.estoqueMaximo = "Estoque máximo deve ser um número inteiro maior ou igual a zero";
  } else if (
    estoqueMaximo !== null &&
    estoqueMinimo !== null &&
    !Number.isNaN(estoqueMinimo) &&
    estoqueMaximo < estoqueMinimo
  ) {
    errors.estoqueMaximo = "Estoque máximo não pode ser menor que o estoque mínimo";
  }

  if (Boolean(produto?.fracionavel)) {
    const conteudo = parseDecimalOpcional(produto?.conteudoPorUnidade);
    if (conteudo === null || Number.isNaN(conteudo) || conteudo <= 0) {
      errors.conteudoPorUnidade =
        "Informe o volume/conteúdo por frasco/unidade maior que zero (ex.: 10)";
    }
    const unidadeCont = String(produto?.unidadeConteudo || "").trim();
    if (!unidadeCont) {
      errors.unidadeConteudo = "Informe a unidade de conteúdo (ex.: mL, mg, g)";
    } else if (unidadeCont.length > 30) {
      errors.unidadeConteudo = "Unidade de conteúdo deve ter no máximo 30 caracteres";
    }
  }

  if (produto?.descricao && String(produto.descricao).trim().length > 1000) {
    errors.descricao = "Descrição deve ter no máximo 1000 caracteres";
  }

  if (produto?.documentoRegistro && String(produto.documentoRegistro).trim().length > 255) {
    errors.documentoRegistro = "Documento de registro deve ter no máximo 255 caracteres";
  }

  return errors;
}

function buildProdutoPayload(produto) {
  const descricaoTrimmed = produto?.descricao ? String(produto.descricao).trim() : "";
  const documentoTrimmed = produto?.documentoRegistro
    ? String(produto.documentoRegistro).trim()
    : "";
  const estoqueMinimo = parseInteiroOpcional(
    produto?.estoqueMinimo === "" || produto?.estoqueMinimo === undefined
      ? 0
      : produto.estoqueMinimo
  );
  const estoqueMaximo = parseInteiroOpcional(produto?.estoqueMaximo);
  const fracionavel = Boolean(produto?.fracionavel);
  const conteudoPorUnidade = fracionavel
    ? parseDecimalOpcional(produto?.conteudoPorUnidade)
    : null;
  const unidadeConteudo = fracionavel
    ? String(produto?.unidadeConteudo || "").trim() || null
    : null;

  return {
    codigo: String(produto.codigo).trim(),
    nome: String(produto.nome).trim(),
    descricao: descricaoTrimmed === "" ? null : descricaoTrimmed,
    categoria: String(produto.categoria).trim(),
    unidadeMedida: String(produto.unidadeMedida).trim(),
    valorUnitario: parseValorUnitario(produto.valorUnitario),
    documentoRegistro: documentoTrimmed === "" ? null : documentoTrimmed,
    controleEspecial: Boolean(produto.controleEspecial),
    exigeReceituario: Boolean(produto.exigeReceituario),
    estoqueMinimo: estoqueMinimo ?? 0,
    estoqueMaximo,
    ativo: produto.ativo === undefined ? true : Boolean(produto.ativo),
    fracionavel,
    conteudoPorUnidade,
    unidadeConteudo,
  };
}

function formatCurrencyBRL(valor) {
  const numeric = Number(valor);
  if (Number.isNaN(numeric)) {
    return "R$ 0,00";
  }
  return new Intl.NumberFormat("pt-BR", {
    style: "currency",
    currency: "BRL",
  }).format(numeric);
}

function extractApiErrorMessage(error, fallbackMessage = "") {
  const apiError = error?.response?.data;
  const isDataIntegrityError =
    apiError?.error === "Erro de integridade de dados" ||
    apiError?.message?.includes("violates foreign key constraint");

  if (apiError?.message && !isDataIntegrityError) {
    return apiError.message;
  }
  if (apiError?.error && !isDataIntegrityError) {
    return apiError.error;
  }
  return fallbackMessage;
}

module.exports = {
  CATEGORIAS_PADRAO_PRODUTO,
  UNIDADES_PADRAO_PRODUTO,
  UNIDADES_CONTEUDO_PADRAO,
  mergeOpcoesTexto,
  parseValorUnitario,
  parseDecimalOpcional,
  parseInteiroOpcional,
  formatQuantidadeSfar,
  validateProdutoForm,
  buildProdutoPayload,
  formatCurrencyBRL,
  extractApiErrorMessage,
};
