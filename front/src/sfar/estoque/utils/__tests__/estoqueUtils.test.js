import test from "node:test";
import assert from "node:assert/strict";
import {
  getHojeLocalIso,
  formatDateBr,
  formatDateTimeBr,
  validatePdfFile,
  validateNotaEntradaForm,
  buildNotaEntradaPayload,
  validateEntradaAvulsaForm,
  validateAjusteInventarioForm,
  validateBaixaEspecialForm,
} from "../estoqueUtils.js";

test("getHojeLocalIso e formatadores de data respeitam formato local sem recuo UTC", () => {
  const d = new Date(2026, 11, 10, 23, 30, 0);
  assert.equal(getHojeLocalIso(d), "2026-12-10");
  assert.equal(formatDateBr("2026-12-10"), "10/12/2026");
  assert.equal(formatDateTimeBr("2026-12-10T14:35:00"), "10/12/2026 às 14:35");
});

test("validatePdfFile aceita PDF até 10 MB e rejeita extensão ou tamanho inválido", () => {
  assert.equal(validatePdfFile(null), null);
  assert.equal(validatePdfFile({ name: "nf-001.pdf", size: 2048 }), null);
  assert.ok(validatePdfFile({ name: "nf-001.png", size: 2048 }));
  assert.ok(validatePdfFile({ name: "grande.pdf", size: 11 * 1024 * 1024 }));
});

test("validateNotaEntradaForm e buildNotaEntradaPayload validam e normalizam dados da NF", () => {
  const invalidErrors = validateNotaEntradaForm(
    {
      fornecedorId: "",
      numeroNotaFiscal: "",
      dataEmissao: "2026-12-10",
      dataRecebimento: "2026-12-09",
      valorTotal: -1,
      atesteTecnico: "",
    },
    []
  );
  assert.ok(invalidErrors.fornecedorId);
  assert.ok(invalidErrors.numeroNotaFiscal);
  assert.ok(invalidErrors.dataRecebimento);
  assert.ok(invalidErrors.valorTotal);
  assert.ok(invalidErrors.atesteTecnico);
  assert.ok(invalidErrors.itens);

  const formOk = {
    fornecedorId: "2",
    numeroNotaFiscal: " NF-55 ",
    serie: " 1 ",
    dataEmissao: "2026-12-01",
    dataRecebimento: "2026-12-02",
    valorTotal: "150.5",
    processoVinculado: " 23000.123 ",
    atesteTecnico: " Conferido ",
    observacao: " ",
  };
  const itensOk = [
    {
      produtoId: "3",
      numeroLote: " L-01 ",
      fabricante: " VetLab ",
      dataFabricacao: "",
      dataValidade: "2027-12-01",
      quantidade: "10",
      valorUnitarioCompra: "15.05",
      localizacaoArmazenamento: " Prateleira A ",
    },
  ];
  assert.deepEqual(validateNotaEntradaForm(formOk, itensOk, { name: "ok.pdf", size: 500 }), {});
  const payload = buildNotaEntradaPayload(formOk, itensOk);
  assert.equal(payload.fornecedorId, 2);
  assert.equal(payload.numeroNotaFiscal, "NF-55");
  assert.equal(payload.observacao, null);
  assert.equal(payload.itens[0].dataFabricacao, null);
  assert.equal(payload.itens[0].quantidade, 10);
});

test("validateEntradaAvulsaForm, validateAjusteInventarioForm e validateBaixaEspecialForm validam regras", () => {
  assert.ok(
    validateEntradaAvulsaForm({
      produtoId: "1",
      numeroLote: "L1",
      fabricante: "F1",
      dataFabricacao: "2027-02-01",
      dataValidade: "2027-01-01",
      quantidade: 0,
      valorUnitarioCompra: 10,
      motivo: "",
    }).dataFabricacao
  );

  assert.ok(validateAjusteInventarioForm({ novoSaldo: 10, justificativa: "Contagem" }, 10).novoSaldo);
  assert.deepEqual(validateAjusteInventarioForm({ novoSaldo: 8, justificativa: "Contagem física" }, 10), {});

  assert.ok(validateBaixaEspecialForm({ tipoBaixa: "DOACAO", quantidade: 15, justificativa: "Termo" }, 10).quantidade);
  assert.deepEqual(
    validateBaixaEspecialForm({ tipoBaixa: "DOACAO", quantidade: 5, justificativa: "Doação oficial" }, 10),
    {}
  );
});
