import {
  formatCpf,
  formatTelefone,
  extractApiErrorMessage,
} from "../../farmaceutico/utils/farmaceuticoUtils.js";

export { formatCpf, formatTelefone, extractApiErrorMessage };

export function validateMedicoSfarForm(values) {
  const errors = {};
  const nome = String(values?.nome || "").trim();
  const email = String(values?.email || "").trim();
  const cpf = String(values?.cpf || "").trim();
  const cpfDigits = cpf.replace(/\D/g, "");
  const crmv = String(values?.crmv || "").trim();
  const senha = String(values?.senha || "");
  const confirmarSenha = String(values?.confirmarSenha || "");

  if (!nome) {
    errors.nome = "O nome completo é obrigatório.";
  }
  if (!email) {
    errors.email = "O e-mail é obrigatório.";
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = "Informe um e-mail válido.";
  }
  if (!cpf) {
    errors.cpf = "O CPF é obrigatório.";
  } else if (cpfDigits.length !== 11) {
    errors.cpf = "Informe um CPF com 11 dígitos.";
  }
  if (!crmv) {
    errors.crmv = "O CRMV ou registro (SIAPE/matrícula) é obrigatório.";
  }
  if (!senha || senha.length < 8) {
    errors.senha = "A senha inicial deve ter no mínimo 8 caracteres.";
  }
  if (confirmarSenha !== senha) {
    errors.confirmarSenha = "A confirmação de senha não confere.";
  }

  return errors;
}

export function buildCriarMedicoSfarPayload(values) {
  const telefone = String(values?.telefone || "").trim();
  return {
    nome: String(values?.nome || "").trim(),
    email: String(values?.email || "").trim().toLowerCase(),
    cpf: String(values?.cpf || "").trim(),
    telefone: telefone || null,
    crmv: String(values?.crmv || "").trim().toUpperCase(),
    senha: String(values?.senha || ""),
    somenteFarmacia: Boolean(values?.somenteFarmacia),
  };
}

export function validateRedefinirSenhaForm(values) {
  const errors = {};
  const novaSenha = String(values?.novaSenha || "");
  const confirmarSenha = String(values?.confirmarSenha || "");

  if (!novaSenha || novaSenha.length < 8) {
    errors.novaSenha = "A nova senha deve ter no mínimo 8 caracteres.";
  }
  if (confirmarSenha !== novaSenha) {
    errors.confirmarSenha = "A confirmação de senha não confere.";
  }
  return errors;
}

export function validateAlterarPropriaSenhaForm(values) {
  const errors = {};
  const senhaAtual = String(values?.senhaAtual || "");
  const novaSenha = String(values?.novaSenha || "");
  const confirmarSenha = String(values?.confirmarSenha || "");

  if (!senhaAtual) {
    errors.senhaAtual = "Informe a senha atual.";
  }
  if (!novaSenha || novaSenha.length < 8) {
    errors.novaSenha = "A nova senha deve ter no mínimo 8 caracteres.";
  } else if (novaSenha === senhaAtual) {
    errors.novaSenha = "A nova senha deve ser diferente da senha atual.";
  }
  if (confirmarSenha !== novaSenha) {
    errors.confirmarSenha = "A confirmação de senha não confere.";
  }
  return errors;
}
