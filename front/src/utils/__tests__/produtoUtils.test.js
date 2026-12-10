const test = require('node:test');
const assert = require('node:assert/strict');

const {
  validateProdutoForm,
  buildProdutoPayload,
  formatCurrencyBRL,
  extractApiErrorMessage,
} = require('../produtoUtils');

test('validateProdutoForm deve retornar erros para campos obrigatórios ausentes ou inválidos', () => {
  const errors = validateProdutoForm({
    codigo: '   ',
    nome: '',
    categoria: '',
    unidadeMedida: '',
    valorUnitario: '',
    descricao: '',
    documentoRegistro: '',
    ativo: true,
  });

  assert.equal(errors.codigo, 'Código é obrigatório');
  assert.equal(errors.nome, 'Nome é obrigatório');
  assert.equal(errors.categoria, 'Categoria é obrigatória');
  assert.equal(errors.unidadeMedida, 'Unidade de medida é obrigatória');
  assert.equal(errors.valorUnitario, 'Valor unitário é obrigatório');
});

test('validateProdutoForm deve rejeitar valor unitário negativo e aceitar zero', () => {
  const negativo = validateProdutoForm({
    codigo: 'P-1',
    nome: 'Dipirona',
    categoria: 'Medicamento',
    unidadeMedida: 'FR',
    valorUnitario: '-5.50',
    ativo: true,
  });
  assert.equal(negativo.valorUnitario, 'Valor unitário deve ser maior ou igual a zero');

  const zero = validateProdutoForm({
    codigo: 'P-1',
    nome: 'Dipirona',
    categoria: 'Medicamento',
    unidadeMedida: 'FR',
    valorUnitario: '0',
    ativo: false,
  });
  assert.deepEqual(zero, {});
});

test('buildProdutoPayload deve normalizar textos, converter valorUnitario e preservar ativo', () => {
  const payload = buildProdutoPayload({
    codigo: '  SFAR-01  ',
    nome: '  Amoxicilina  ',
    descricao: '   ',
    categoria: '  Medicamento ',
    unidadeMedida: ' CX ',
    valorUnitario: '18,75',
    documentoRegistro: '  MAPA-99 ',
    ativo: false,
  });

  assert.deepEqual(payload, {
    codigo: 'SFAR-01',
    nome: 'Amoxicilina',
    descricao: null,
    categoria: 'Medicamento',
    unidadeMedida: 'CX',
    valorUnitario: 18.75,
    documentoRegistro: 'MAPA-99',
    ativo: false,
  });
});

test('formatCurrencyBRL deve formatar valores numéricos em reais', () => {
  assert.match(formatCurrencyBRL(15.9), /R\$\s*15,90/);
  assert.match(formatCurrencyBRL(0), /R\$\s*0,00/);
});

test('extractApiErrorMessage deve retornar mensagem da API ou fallback em erro de integridade', () => {
  const msgNegocio = extractApiErrorMessage(
    { response: { data: { message: 'Já existe um produto cadastrado com o código informado.' } } },
    'Fallback'
  );
  assert.equal(msgNegocio, 'Já existe um produto cadastrado com o código informado.');

  const msgFk = extractApiErrorMessage(
    {
      response: {
        data: {
          error: 'Erro de integridade de dados',
          message: 'violates foreign key constraint',
        },
      },
    },
    'Não pode ser excluído.'
  );
  assert.equal(msgFk, 'Não pode ser excluído.');
});
