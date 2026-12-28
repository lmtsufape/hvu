import test from "node:test";
import assert from "node:assert/strict";
import {
  formatCpf,
  formatTelefone,
  validateFarmaceuticoForm,
  buildCriarFarmaceuticoPayload,
  buildAtualizarFarmaceuticoPayload,
  validatePrimeiroAcessoFarmaceuticoForm,
  buildPrimeiroAcessoFarmaceuticoPayload,
  extractEmailFromJwt,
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

  const senhaCurta = validateFarmaceuticoForm(
    { nome: "Dra. Ana", email: "ana@hvu.edu.br", cpf: "529.982.247-25", telefone: "(87) 99999-0001", crf: "CRF-PE 99001", senha: "1234567" },
    false
  );
  assert.ok(senhaCurta.senha);

  const dadosInvalidosEdicao = validateFarmaceuticoForm(
    { nome: "A1", email: "sem-tld@hvu", telefone: "1234", crf: "INVALIDO" },
    true
  );
  assert.ok(dadosInvalidosEdicao.nome);
  assert.ok(dadosInvalidosEdicao.email);
  assert.ok(dadosInvalidosEdicao.telefone);
  assert.ok(dadosInvalidosEdicao.crf);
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

test("primeiro acesso valida campos sem senha, normaliza payload e extrai email do JWT", () => {
  const errs = validatePrimeiroAcessoFarmaceuticoForm({ nome: "", email: "x", cpf: "123", crf: "" });
  assert.ok(errs.nome);
  assert.ok(errs.email);
  assert.ok(errs.cpf);
  assert.ok(errs.crf);

  const okErrs = validatePrimeiroAcessoFarmaceuticoForm({
    nome: "Farmaceutico Testes",
    email: "farmaceutico@gmail.com",
    cpf: "74660922847",
    crf: "CRF-PE 99999",
  });
  assert.deepEqual(okErrs, {});

  const payload = buildPrimeiroAcessoFarmaceuticoPayload({
    nome: "  Farmaceutico Testes ",
    email: " farmaceutico@gmail.com ",
    cpf: "74660922847",
    telefone: "(79) 98248-9556",
    crf: " CRF-PE 99999 ",
  });
  assert.deepEqual(payload, {
    nome: "Farmaceutico Testes",
    email: "farmaceutico@gmail.com",
    cpf: "746.609.228-47",
    telefone: "(79) 98248-9556",
    crf: "CRF-PE 99999",
  });

  const fakePayload = Buffer.from(JSON.stringify({ sub: "u1", email: "farmaceutico@gmail.com" })).toString("base64");
  assert.equal(extractEmailFromJwt(`hdr.${fakePayload}.sig`), "farmaceutico@gmail.com");
  assert.equal(extractEmailFromJwt("invalido"), "");
});
