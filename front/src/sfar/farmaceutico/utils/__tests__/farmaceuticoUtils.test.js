import test from "node:test";
import assert from "node:assert/strict";
import {
  formatCpf,
  formatTelefone,
  validateFarmaceuticoForm,
  buildCriarFarmaceuticoPayload,
  buildAtualizarFarmaceuticoPayload,
  extractApiErrorMessage,
} from "../farmaceuticoUtils.js";

test("formatCpf aplica máscara progressiva e limita a 11 dígitos", () => {
  assert.equal(formatCpf("12345678901"), "123.456.789-01");
  assert.equal(formatCpf("12345678901999"), "123.456.789-01");
  assert.equal(formatCpf("12345"), "123.45");
});

test("formatTelefone formata telefones fixos e celulares", () => {
  assert.equal(formatTelefone("8737612100"), "(87) 3761-2100");
  assert.equal(formatTelefone("87999990001"), "(87) 99999-0001");
  assert.equal(formatTelefone(""), "");
});

test("validateFarmaceuticoForm valida obrigatórios no cadastro e dispensa cpf/senha na edição", () => {
  const createErrors = validateFarmaceuticoForm(
    { nome: "", email: "invalido", cpf: "123", crf: "", senha: "123" },
    false
  );
  assert.ok(createErrors.nome);
  assert.ok(createErrors.email);
  assert.ok(createErrors.cpf);
  assert.ok(createErrors.crf);
  assert.ok(createErrors.senha);

  const editErrors = validateFarmaceuticoForm(
    { nome: "Dra. Ana", email: "ana@hvu.edu.br", cpf: "", crf: "CRF-PE 99001", senha: "" },
    true
  );
  assert.deepEqual(editErrors, {});
});

test("builders de cadastro e atualização respeitam contratos exatos do backend", () => {
  const createPayload = buildCriarFarmaceuticoPayload({
    nome: "  Dra. Ana  ",
    email: " ana@hvu.edu.br ",
    cpf: "12345678901",
    telefone: "  ",
    crf: " CRF-PE 99001 ",
    senha: "segredo123",
  });
  assert.deepEqual(createPayload, {
    nome: "Dra. Ana",
    email: "ana@hvu.edu.br",
    cpf: "123.456.789-01",
    telefone: null,
    crf: "CRF-PE 99001",
    senha: "segredo123",
  });

  const updatePayload = buildAtualizarFarmaceuticoPayload({
    nome: "  Dra. Ana Silva ",
    email: " ana.silva@hvu.edu.br ",
    cpf: "12345678901",
    telefone: "(87) 98888-7777",
    crf: " CRF-PE 99002 ",
    senha: "ignorado",
  });
  assert.deepEqual(updatePayload, {
    nome: "Dra. Ana Silva",
    email: "ana.silva@hvu.edu.br",
    telefone: "(87) 98888-7777",
    crf: "CRF-PE 99002",
  });
  assert.equal("cpf" in updatePayload, false);
  assert.equal("senha" in updatePayload, false);
});

test("extractApiErrorMessage prioriza mensagem da API e usa fallback", () => {
  assert.equal(
    extractApiErrorMessage({ response: { data: { message: "CRF já cadastrado." } } }, "Erro"),
    "CRF já cadastrado."
  );
  assert.equal(extractApiErrorMessage({}, "Erro padrão"), "Erro padrão");
});
