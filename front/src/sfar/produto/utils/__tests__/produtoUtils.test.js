const test = require("node:test");
const assert = require("node:assert/strict");

const {
  CATEGORIAS_PADRAO_PRODUTO,
  mergeOpcoesTexto,
  validateProdutoForm,
  buildProdutoPayload,
  formatCurrencyBRL,
  extractApiErrorMessage,
} = require("../produtoUtils");

test("validateProdutoForm deve retornar erros para campos obrigatórios ausentes ou inválidos", () => {
  const errors = validateProdutoForm({
    codigo: "   ",
    nome: "",
    categoria: "",
    unidadeMedida: "",
    valorUnitario: "",
    descricao: "",
    documentoRegistro: "",
    estoqueMinimo: "-1",
    estoqueMaximo: "-5",
    ativo: true,
  });

  assert.equal(errors.codigo, "Código é obrigatório");
  assert.equal(errors.nome, "Nome é obrigatório");
  assert.equal(errors.categoria, "Categoria é obrigatória");
  assert.equal(errors.unidadeMedida, "Unidade de medida é obrigatória");
  assert.equal(errors.valorUnitario, "Valor unitário é obrigatório");
  assert.equal(
    errors.estoqueMinimo,
    "Estoque mínimo deve ser um número inteiro maior ou igual a zero"
  );
  assert.equal(
    errors.estoqueMaximo,
    "Estoque máximo deve ser um número inteiro maior ou igual a zero"
  );
});

test("validateProdutoForm deve rejeitar valor unitário negativo, estoque máximo menor que mínimo e aceitar valores válidos", () => {
  const negativo = validateProdutoForm({
    codigo: "P-1",
    nome: "Dipirona",
    categoria: "Medicamento",
    unidadeMedida: "FR",
    valorUnitario: "-5.50",
    estoqueMinimo: "10",
    estoqueMaximo: "5",
    ativo: true,
  });
  assert.equal(negativo.valorUnitario, "Valor unitário deve ser maior ou igual a zero");
  assert.equal(
    negativo.estoqueMaximo,
    "Estoque máximo não pode ser menor que o estoque mínimo"
  );

  const valido = validateProdutoForm({
    codigo: "P-1",
    nome: "Dipirona",
    categoria: "Medicamento",
    unidadeMedida: "FR",
    valorUnitario: "0",
    estoqueMinimo: "5",
    estoqueMaximo: "50",
    controleEspecial: true,
    exigeReceituario: true,
    ativo: false,
  });
  assert.deepEqual(valido, {});
});

test("buildProdutoPayload deve normalizar textos, converter números e incluir flags de controle e limites", () => {
  const payload = buildProdutoPayload({
    codigo: "  SFAR-01  ",
    nome: "  Tramadol 50mg  ",
    descricao: "   ",
    categoria: "  Medicamento ",
    unidadeMedida: " AMP ",
    valorUnitario: "18,75",
    documentoRegistro: "  ANVISA-344 ",
    controleEspecial: true,
    exigeReceituario: true,
    estoqueMinimo: "15",
    estoqueMaximo: "120",
    ativo: false,
  });

  assert.deepEqual(payload, {
    codigo: "SFAR-01",
    nome: "Tramadol 50mg",
    descricao: null,
    categoria: "Medicamento",
    unidadeMedida: "AMP",
    valorUnitario: 18.75,
    documentoRegistro: "ANVISA-344",
    controleEspecial: true,
    exigeReceituario: true,
    estoqueMinimo: 15,
    estoqueMaximo: 120,
    ativo: false,
    fracionavel: false,
    conteudoPorUnidade: null,
    unidadeConteudo: null,
  });
});

test("validateProdutoForm e buildProdutoPayload suportam produto fracionável em mL", () => {
  const errSemCap = validateProdutoForm({
    codigo: "DIP-10",
    nome: "Dipirona 10mL",
    categoria: "Medicamento",
    unidadeMedida: "FR",
    valorUnitario: "12.50",
    fracionavel: true,
    conteudoPorUnidade: "",
    unidadeConteudo: "mL",
  });
  assert.ok(errSemCap.conteudoPorUnidade);

  const ok = validateProdutoForm({
    codigo: "DIP-10",
    nome: "Dipirona 10mL",
    categoria: "Medicamento",
    unidadeMedida: "FR",
    valorUnitario: "12.50",
    fracionavel: true,
    conteudoPorUnidade: "10",
    unidadeConteudo: "mL",
  });
  assert.deepEqual(ok, {});

  const payload = buildProdutoPayload({
    codigo: "DIP-10",
    nome: "Dipirona 10mL",
    categoria: "Medicamento",
    unidadeMedida: "FR",
    valorUnitario: "12,50",
    fracionavel: true,
    conteudoPorUnidade: "10,5",
    unidadeConteudo: "mL",
    ativo: true,
  });
  assert.equal(payload.fracionavel, true);
  assert.equal(payload.conteudoPorUnidade, 10.5);
  assert.equal(payload.unidadeConteudo, "mL");
});

test("formatCurrencyBRL deve formatar valores numéricos em reais", () => {
  assert.match(formatCurrencyBRL(15.9), /R\$\s*15,90/);
  assert.match(formatCurrencyBRL(0), /R\$\s*0,00/);
});

test("extractApiErrorMessage deve retornar mensagem da API ou fallback em erro de integridade", () => {
  const msgNegocio = extractApiErrorMessage(
    {
      response: {
        data: { message: "Já existe um produto cadastrado com o código informado." },
      },
    },
    "Fallback"
  );
  assert.equal(msgNegocio, "Já existe um produto cadastrado com o código informado.");

  const msgFk = extractApiErrorMessage(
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
  assert.equal(msgFk, "Não pode ser excluído.");
});

test("mergeOpcoesTexto mescla opcoes padrao e existentes sem duplicatas case-insensitive", () => {
  const resultado = mergeOpcoesTexto(CATEGORIAS_PADRAO_PRODUTO, [
    "  vacina ",
    "medicamento",
    "Biológico",
    "",
    null,
  ]);
  assert.ok(resultado.includes("Medicamento"));
  assert.ok(resultado.includes("vacina"));
  assert.ok(resultado.includes("Biológico"));
  assert.equal(
    resultado.filter((item) => item.toLowerCase() === "medicamento").length,
    1
  );
});
