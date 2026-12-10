function parseValorUnitario(valor) {
  if (valor === null || valor === undefined || valor === '') {
    return NaN;
  }
  if (typeof valor === 'number') {
    return valor;
  }
  const normalized = String(valor).trim().replace(',', '.');
  if (normalized === '') {
    return NaN;
  }
  return Number(normalized);
}

function validateProdutoForm(produto) {
  const errors = {};

  if (!produto?.codigo || !String(produto.codigo).trim()) {
    errors.codigo = 'Código é obrigatório';
  } else if (String(produto.codigo).trim().length > 255) {
    errors.codigo = 'Código deve ter no máximo 255 caracteres';
  }

  if (!produto?.nome || !String(produto.nome).trim()) {
    errors.nome = 'Nome é obrigatório';
  } else if (String(produto.nome).trim().length > 255) {
    errors.nome = 'Nome deve ter no máximo 255 caracteres';
  }

  if (!produto?.categoria || !String(produto.categoria).trim()) {
    errors.categoria = 'Categoria é obrigatória';
  } else if (String(produto.categoria).trim().length > 255) {
    errors.categoria = 'Categoria deve ter no máximo 255 caracteres';
  }

  if (!produto?.unidadeMedida || !String(produto.unidadeMedida).trim()) {
    errors.unidadeMedida = 'Unidade de medida é obrigatória';
  } else if (String(produto.unidadeMedida).trim().length > 255) {
    errors.unidadeMedida = 'Unidade de medida deve ter no máximo 255 caracteres';
  }

  const valorNumerico = parseValorUnitario(produto?.valorUnitario);
  if (Number.isNaN(valorNumerico)) {
    errors.valorUnitario = 'Valor unitário é obrigatório';
  } else if (valorNumerico < 0) {
    errors.valorUnitario = 'Valor unitário deve ser maior ou igual a zero';
  }

  if (produto?.descricao && String(produto.descricao).trim().length > 1000) {
    errors.descricao = 'Descrição deve ter no máximo 1000 caracteres';
  }

  if (produto?.documentoRegistro && String(produto.documentoRegistro).trim().length > 255) {
    errors.documentoRegistro = 'Documento de registro deve ter no máximo 255 caracteres';
  }

  return errors;
}

function buildProdutoPayload(produto) {
  const descricaoTrimmed = produto?.descricao ? String(produto.descricao).trim() : '';
  const documentoTrimmed = produto?.documentoRegistro ? String(produto.documentoRegistro).trim() : '';

  return {
    codigo: String(produto.codigo).trim(),
    nome: String(produto.nome).trim(),
    descricao: descricaoTrimmed === '' ? null : descricaoTrimmed,
    categoria: String(produto.categoria).trim(),
    unidadeMedida: String(produto.unidadeMedida).trim(),
    valorUnitario: parseValorUnitario(produto.valorUnitario),
    documentoRegistro: documentoTrimmed === '' ? null : documentoTrimmed,
    ativo: Boolean(produto.ativo),
  };
}

function formatCurrencyBRL(valor) {
  const numeric = Number(valor);
  if (Number.isNaN(numeric)) {
    return 'R$ 0,00';
  }
  return new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL',
  }).format(numeric);
}

function extractApiErrorMessage(error, fallbackMessage = '') {
  const apiError = error?.response?.data;
  const isDataIntegrityError =
    apiError?.error === 'Erro de integridade de dados' ||
    apiError?.message?.includes('violates foreign key constraint');

  if (apiError?.message && !isDataIntegrityError) {
    return apiError.message;
  }
  if (apiError?.error && !isDataIntegrityError) {
    return apiError.error;
  }
  return fallbackMessage;
}

module.exports = {
  parseValorUnitario,
  validateProdutoForm,
  buildProdutoPayload,
  formatCurrencyBRL,
  extractApiErrorMessage,
};
