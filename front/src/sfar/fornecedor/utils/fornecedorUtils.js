const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function onlyDigits(valor) {
  if (valor === null || valor === undefined) {
    return "";
  }
  return String(valor).replace(/\D/g, "");
}

function formatCnpj(valor) {
  const digits = onlyDigits(valor).slice(0, 14);
  if (digits.length <= 2) return digits;
  if (digits.length <= 5) return `${digits.slice(0, 2)}.${digits.slice(2)}`;
  if (digits.length <= 8) {
    return `${digits.slice(0, 2)}.${digits.slice(2, 5)}.${digits.slice(5)}`;
  }
  if (digits.length <= 12) {
    return `${digits.slice(0, 2)}.${digits.slice(2, 5)}.${digits.slice(5, 8)}/${digits.slice(8)}`;
  }
  return `${digits.slice(0, 2)}.${digits.slice(2, 5)}.${digits.slice(5, 8)}/${digits.slice(8, 12)}-${digits.slice(12)}`;
}

function isValidCnpj(cnpj) {
  const digits = onlyDigits(cnpj);
  if (digits.length !== 14) {
    return false;
  }
  if (/^(\d)\1{13}$/.test(digits)) {
    return false;
  }

  const calcDigit = (slice, weights) => {
    let sum = 0;
    for (let i = 0; i < weights.length; i += 1) {
      sum += Number(slice[i]) * weights[i];
    }
    const rem = sum % 11;
    return rem < 2 ? 0 : 11 - rem;
  };

  const firstWeights = [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];
  const secondWeights = [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];

  const firstDigit = calcDigit(digits, firstWeights);
  if (firstDigit !== Number(digits[12])) {
    return false;
  }

  const secondDigit = calcDigit(digits, secondWeights);
  return secondDigit === Number(digits[13]);
}

function validateFornecedorForm(fornecedor) {
  const errors = {};

  if (!fornecedor?.nome || !String(fornecedor.nome).trim()) {
    errors.nome = "Nome é obrigatório";
  } else if (String(fornecedor.nome).trim().length > 255) {
    errors.nome = "Nome deve ter no máximo 255 caracteres";
  }

  if (fornecedor?.nomeFantasia && String(fornecedor.nomeFantasia).trim().length > 255) {
    errors.nomeFantasia = "Nome fantasia deve ter no máximo 255 caracteres";
  }

  const cnpjDigits = onlyDigits(fornecedor?.cnpj);
  if (!cnpjDigits) {
    errors.cnpj = "CNPJ é obrigatório";
  } else if (!isValidCnpj(cnpjDigits)) {
    errors.cnpj = "CNPJ inválido";
  }

  if (fornecedor?.contato && String(fornecedor.contato).trim().length > 255) {
    errors.contato = "Contato deve ter no máximo 255 caracteres";
  }

  const emailTrimmed = fornecedor?.email ? String(fornecedor.email).trim() : "";
  if (emailTrimmed) {
    if (emailTrimmed.length > 255) {
      errors.email = "E-mail deve ter no máximo 255 caracteres";
    } else if (!EMAIL_REGEX.test(emailTrimmed)) {
      errors.email = "E-mail inválido";
    }
  }

  return errors;
}

function buildFornecedorPayload(fornecedor) {
  const nomeFantasiaTrimmed = fornecedor?.nomeFantasia
    ? String(fornecedor.nomeFantasia).trim()
    : "";
  const contatoTrimmed = fornecedor?.contato ? String(fornecedor.contato).trim() : "";
  const emailTrimmed = fornecedor?.email ? String(fornecedor.email).trim() : "";

  return {
    nome: String(fornecedor.nome).trim(),
    nomeFantasia: nomeFantasiaTrimmed === "" ? null : nomeFantasiaTrimmed,
    cnpj: onlyDigits(fornecedor.cnpj),
    contato: contatoTrimmed === "" ? null : contatoTrimmed,
    email: emailTrimmed === "" ? null : emailTrimmed,
    ativo: fornecedor.ativo === undefined ? true : Boolean(fornecedor.ativo),
  };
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
  onlyDigits,
  formatCnpj,
  isValidCnpj,
  validateFornecedorForm,
  buildFornecedorPayload,
  extractApiErrorMessage,
};
