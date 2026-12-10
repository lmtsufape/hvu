const test = require("node:test");
const assert = require("node:assert/strict");

const {
  formatCnpj,
  isValidCnpj,
  validateFornecedorForm,
  buildFornecedorPayload,
  extractApiErrorMessage,
} = require("../fornecedorUtils");

test("formatCnpj deve aplicar máscara progressivamente e limitar a 14 dígitos", () => {
  assert.equal(formatCnpj("11222333000181"), "11.222.333/0001-81");
  assert.equal(formatCnpj("11222333000181999"), "11.222.333/0001-81");
  assert.equal(formatCnpj("11222"), "11.222");
});

test("isValidCnpj deve validar dígitos verificadores e rejeitar sequências inválidas", () => {
  assert.equal(isValidCnpj("11.222.333/0001-81"), true);
  assert.equal(isValidCnpj("04252011000110"), true);
  assert.equal(isValidCnpj("11.222.333/0001-99"), false);
  assert.equal(isValidCnpj("11.111.111/1111-11"), false);
  assert.equal(isValidCnpj("123456"), false);
});

test("validateFornecedorForm deve validar campos obrigatórios, CNPJ e e-mail opcional", () => {
  const errosObrigatorios = validateFornecedorForm({
    nome: "   ",
    nomeFantasia: "",
    cnpj: "",
    contato: "",
    email: "invalido",
    ativo: true,
  });

  assert.equal(errosObrigatorios.nome, "Nome é obrigatório");
  assert.equal(errosObrigatorios.cnpj, "CNPJ é obrigatório");
  assert.equal(errosObrigatorios.email, "E-mail inválido");

  const errosCnpjInvalido = validateFornecedorForm({
    nome: "VetDistribuidora",
    cnpj: "11.222.333/0001-00",
    contato: "",
    email: "",
    ativo: true,
  });
  assert.equal(errosCnpjInvalido.cnpj, "CNPJ inválido");

  const valido = validateFornecedorForm({
    nome: "VetDistribuidora",
    nomeFantasia: "VetDist",
    cnpj: "11.222.333/0001-81",
    contato: "",
    email: "",
    ativo: false,
  });
  assert.deepEqual(valido, {});
});

test("buildFornecedorPayload deve normalizar CNPJ para dígitos, incluir nomeFantasia e opcionais vazios como null", () => {
  const payload = buildFornecedorPayload({
    nome: "  FarmaVet Ltda  ",
    nomeFantasia: "  FarmaVet  ",
    cnpj: "11.222.333/0001-81",
    contato: "   ",
    email: "  vendas@farmavet.com  ",
    ativo: false,
  });

  assert.deepEqual(payload, {
    nome: "FarmaVet Ltda",
    nomeFantasia: "FarmaVet",
    cnpj: "11222333000181",
    contato: null,
    email: "vendas@farmavet.com",
    ativo: false,
  });
});

test("extractApiErrorMessage deve retornar mensagem de negócio ou fallback em FK", () => {
  const msg = extractApiErrorMessage(
    {
      response: {
        data: { message: "Já existe um fornecedor cadastrado com o CNPJ informado." },
      },
    },
    "Fallback"
  );
  assert.equal(msg, "Já existe um fornecedor cadastrado com o CNPJ informado.");

  const fk = extractApiErrorMessage(
    {
      response: {
        data: {
          error: "Erro de integridade de dados",
          message: "violates foreign key constraint",
        },
      },
    },
    "Não pode ser excluído."
  );
  assert.equal(fk, "Não pode ser excluído.");
});
