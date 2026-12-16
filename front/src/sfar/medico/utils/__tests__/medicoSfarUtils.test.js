import test from "node:test";
import assert from "node:assert/strict";
import {
  buildCriarMedicoSfarPayload,
  validateAlterarPropriaSenhaForm,
  validateMedicoSfarForm,
  validateRedefinirSenhaForm,
} from "../medicoSfarUtils.js";

test("validateMedicoSfarForm valida obrigatorios, CPF e confirmacao de senha", () => {
  const erros = validateMedicoSfarForm({
    nome: "",
    email: "invalido",
    cpf: "123",
    crmv: "",
    senha: "123",
    confirmarSenha: "456",
  });
  assert.ok(erros.nome);
  assert.ok(erros.email);
  assert.ok(erros.cpf);
  assert.equal(erros.crmv, undefined);
  assert.ok(erros.senha);
  assert.ok(erros.confirmarSenha);

  const ok = validateMedicoSfarForm({
    nome: "Dr. Carlos Mendes",
    email: "carlos@ufape.edu.br",
    cpf: "123.456.789-01",
    telefone: "(87) 99999-1111",
    crmv: "crmv-pe 4321",
    senha: "SenhaSegura123",
    confirmarSenha: "SenhaSegura123",
  });
  assert.deepEqual(ok, {});

  const payload = buildCriarMedicoSfarPayload({
    nome: "  Dr. Carlos Mendes  ",
    email: "  CARLOS@UFAPE.EDU.BR ",
    cpf: " 123.456.789-01 ",
    telefone: "  ",
    crmv: " crmv-pe 4321 ",
    senha: "SenhaSegura123",
  });
  assert.deepEqual(payload, {
    nome: "Dr. Carlos Mendes",
    email: "carlos@ufape.edu.br",
    cpf: "123.456.789-01",
    telefone: null,
    crmv: "CRMV-PE 4321",
    senha: "SenhaSegura123",
    somenteFarmacia: false,
  });

  const payloadEstagiario = buildCriarMedicoSfarPayload({
    nome: "Estagiário HVU",
    email: "estagiario@ufape.edu.br",
    cpf: "123.456.789-01",
    telefone: "(87) 99999-1111",
    crmv: "   ",
    senha: "SenhaSegura123",
    somenteFarmacia: true,
  });
  assert.equal(payloadEstagiario.somenteFarmacia, true);
  assert.equal(payloadEstagiario.crmv, null);
});

test("validateRedefinirSenhaForm e validateAlterarPropriaSenhaForm aplicam regras de senha", () => {
  const errReset = validateRedefinirSenhaForm({ novaSenha: "curta", confirmarSenha: "outra" });
  assert.ok(errReset.novaSenha);
  assert.ok(errReset.confirmarSenha);
  assert.deepEqual(
    validateRedefinirSenhaForm({ novaSenha: "NovaSenha123", confirmarSenha: "NovaSenha123" }),
    {}
  );

  const errOwn = validateAlterarPropriaSenhaForm({
    senhaAtual: "MesmaSenha123",
    novaSenha: "MesmaSenha123",
    confirmarSenha: "MesmaSenha123",
  });
  assert.ok(errOwn.novaSenha);
  assert.deepEqual(
    validateAlterarPropriaSenhaForm({
      senhaAtual: "SenhaAtual123",
      novaSenha: "NovaSenha456",
      confirmarSenha: "NovaSenha456",
    }),
    {}
  );
});
