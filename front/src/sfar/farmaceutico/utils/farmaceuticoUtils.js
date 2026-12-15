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

export function validateFarmaceuticoForm(form, isEditing = false) {
  const errors = {};
  const nome = String(form.nome || "").trim();
  const email = String(form.email || "").trim();
  const cpfDigits = onlyDigits(form.cpf);
  const crf = String(form.crf || "").trim();
  const senha = String(form.senha || "");

  if (!nome) {
    errors.nome = "Informe o nome completo do farmacêutico.";
  }

  if (!email) {
    errors.email = "Informe o e-mail.";
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = "Informe um e-mail válido.";
  }

  if (!crf) {
    errors.crf = "Informe o número do CRF.";
  } else if (crf.length > 30) {
    errors.crf = "CRF deve ter no máximo 30 caracteres.";
  }

  if (!isEditing) {
    if (cpfDigits.length !== 11) {
      errors.cpf = "Informe um CPF com 11 dígitos.";
    }
    if (!senha) {
      errors.senha = "Informe a senha inicial de acesso.";
    } else if (senha.length < 6) {
      errors.senha = "A senha deve ter no mínimo 6 caracteres.";
    }
  }

  return errors;
}

export function buildCriarFarmaceuticoPayload(form) {
  const telefone = String(form.telefone || "").trim();
  return {
    nome: String(form.nome || "").trim(),
    email: String(form.email || "").trim(),
    cpf: formatCpf(form.cpf),
    telefone: telefone || null,
    crf: String(form.crf || "").trim(),
    senha: String(form.senha || ""),
  };
}

export function buildAtualizarFarmaceuticoPayload(form) {
  const telefone = String(form.telefone || "").trim();
  return {
    nome: String(form.nome || "").trim(),
    email: String(form.email || "").trim(),
    telefone: telefone || null,
    crf: String(form.crf || "").trim(),
  };
}

export function validatePrimeiroAcessoFarmaceuticoForm(form) {
  const errors = {};
  const nome = String(form.nome || "").trim();
  const email = String(form.email || "").trim();
  const cpfDigits = onlyDigits(form.cpf);
  const crf = String(form.crf || "").trim();

  if (!nome) {
    errors.nome = "Informe o nome completo do farmacêutico.";
  }
  if (!email) {
    errors.email = "Informe o e-mail.";
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = "Informe um e-mail válido.";
  }
  if (cpfDigits.length !== 11) {
    errors.cpf = "Informe um CPF com 11 dígitos.";
  }
  if (!crf) {
    errors.crf = "Informe o número do CRF.";
  } else if (crf.length > 30) {
    errors.crf = "CRF deve ter no máximo 30 caracteres.";
  }

  return errors;
}

export function buildPrimeiroAcessoFarmaceuticoPayload(form) {
  const telefone = String(form.telefone || "").trim();
  return {
    nome: String(form.nome || "").trim(),
    email: String(form.email || "").trim(),
    cpf: formatCpf(form.cpf),
    telefone: telefone || null,
    crf: String(form.crf || "").trim(),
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
