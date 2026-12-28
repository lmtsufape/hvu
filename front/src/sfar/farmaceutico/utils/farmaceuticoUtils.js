export function onlyDigits(value) {
  return String(value || "").replace(/\D/g, "");
}

export function formatCpf(value) {
  const digits = onlyDigits(value).slice(0, 11);
  if (digits.length <= 3) return digits;
  if (digits.length <= 6) return `${digits.slice(0, 3)}.${digits.slice(3)}`;
  if (digits.length <= 9) {
    return `${digits.slice(0, 3)}.${digits.slice(3, 6)}.${digits.slice(6)}`;
  }
  return `${digits.slice(0, 3)}.${digits.slice(3, 6)}.${digits.slice(6, 9)}-${digits.slice(9)}`;
}

export function formatTelefone(value) {
  const digits = onlyDigits(value).slice(0, 11);
  if (digits.length === 0) return "";
  if (digits.length <= 2) return `(${digits}`;
  if (digits.length <= 6) return `(${digits.slice(0, 2)}) ${digits.slice(2)}`;
  if (digits.length <= 10) {
    return `(${digits.slice(0, 2)}) ${digits.slice(2, 6)}-${digits.slice(6)}`;
  }
  return `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`;
}

const NOME_TEM_LETRA_REGEX = /\p{L}/u;
const EMAIL_DOMINIO_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const CRF_REGEX = /^CRF-[A-Z]{2}\s+\d{3,8}$/i;

function validarCamposComunsFarmaceutico(form) {
  const errors = {};
  const nome = String(form.nome || "").trim();
  const email = String(form.email || "").trim();
  const crf = String(form.crf || "").trim();
  const telefone = String(form.telefone || "").trim();
  const telefoneDigits = onlyDigits(telefone);

  if (!nome) {
    errors.nome = "Informe o nome completo do farmacêutico.";
  } else if (nome.length < 3 || !NOME_TEM_LETRA_REGEX.test(nome)) {
    errors.nome = "Informe um nome completo válido (mínimo 3 caracteres com letras).";
  }

  if (!email) {
    errors.email = "Informe o e-mail.";
  } else if (!EMAIL_DOMINIO_REGEX.test(email)) {
    errors.email = "Informe um e-mail válido com domínio (ex.: nome@dominio.com).";
  }

  if (!crf) {
    errors.crf = "Informe o número do CRF.";
  } else if (crf.length > 30) {
    errors.crf = "CRF deve ter no máximo 30 caracteres.";
  } else if (!CRF_REGEX.test(crf)) {
    errors.crf = "Informe o CRF no padrão válido (ex.: CRF-PE 12345).";
  }

  if (telefone) {
    const ddd = Number(telefoneDigits.slice(0, 2));
    const todosIguais = telefoneDigits.length > 0 && /^(\d)\1+$/.test(telefoneDigits);
    if (
      (telefoneDigits.length !== 10 && telefoneDigits.length !== 11) ||
      todosIguais ||
      ddd < 11 ||
      ddd > 99
    ) {
      errors.telefone = "Informe um telefone válido com DDD (10 ou 11 dígitos).";
    } else if (telefoneDigits.length === 11 && telefoneDigits[2] !== "9") {
      errors.telefone = "Telefone celular com 11 dígitos deve iniciar com 9 após o DDD.";
    }
  }

  return errors;
}

export function validateFarmaceuticoForm(form, isEditing = false) {
  const errors = validarCamposComunsFarmaceutico(form);
  const cpfDigits = onlyDigits(form.cpf);
  const senha = String(form.senha || "");

  if (!isEditing) {
    if (cpfDigits.length !== 11) {
      errors.cpf = "Informe um CPF com 11 dígitos.";
    }
    if (!senha) {
      errors.senha = "Informe a senha inicial de acesso.";
    } else if (senha.length < 8) {
      errors.senha = "A senha deve ter no mínimo 8 caracteres.";
    }
  }

  return errors;
}

export function buildCriarFarmaceuticoPayload(form) {
  const telefone = String(form.telefone || "").trim();
  return {
    nome: String(form.nome || "").trim(),
    email: String(form.email || "").trim().toLowerCase(),
    cpf: formatCpf(form.cpf),
    telefone: telefone || null,
    crf: String(form.crf || "").trim().toUpperCase(),
    senha: String(form.senha || ""),
  };
}

export function buildAtualizarFarmaceuticoPayload(form) {
  const telefone = String(form.telefone || "").trim();
  return {
    nome: String(form.nome || "").trim(),
    email: String(form.email || "").trim().toLowerCase(),
    telefone: telefone || null,
    crf: String(form.crf || "").trim().toUpperCase(),
  };
}

export function validatePrimeiroAcessoFarmaceuticoForm(form) {
  const errors = validarCamposComunsFarmaceutico(form);
  const cpfDigits = onlyDigits(form.cpf);

  if (cpfDigits.length !== 11) {
    errors.cpf = "Informe um CPF com 11 dígitos.";
  }

  return errors;
}

export function buildPrimeiroAcessoFarmaceuticoPayload(form) {
  const telefone = String(form.telefone || "").trim();
  return {
    nome: String(form.nome || "").trim(),
    email: String(form.email || "").trim().toLowerCase(),
    cpf: formatCpf(form.cpf),
    telefone: telefone || null,
    crf: String(form.crf || "").trim().toUpperCase(),
  };
}

export function extractEmailFromJwt(token) {
  if (!token || typeof token !== "string") return "";
  try {
    const parts = token.split(".");
    if (parts.length < 2) return "";
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const decoded =
      typeof window !== "undefined" && typeof window.atob === "function"
        ? window.atob(base64)
        : Buffer.from(base64, "base64").toString("utf-8");
    const json = JSON.parse(decoded);
    return typeof json?.email === "string" ? json.email : "";
  } catch {
    return "";
  }
}

export function extractApiErrorMessage(error, fallbackMessage) {
  const data = error?.response?.data;
  if (typeof data === "string" && data.trim()) {
    return data.trim();
  }
  if (data?.message && typeof data.message === "string") {
    return data.message;
  }
  if (data?.errors && typeof data.errors === "object") {
    const first = Object.values(data.errors).find((v) => typeof v === "string" && v.trim());
    if (first) return first;
  }
  return fallbackMessage;
}
