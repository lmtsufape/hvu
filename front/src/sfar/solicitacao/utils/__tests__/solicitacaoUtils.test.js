import test from "node:test";
import assert from "node:assert/strict";
import {
  formatDateBr,
  formatDateTimeBr,
  validateNovaSolicitacaoForm,
  buildAbrirSolicitacaoGeralPayload,
  validateDispensacaoForm,
  validateMotivoObrigatorio,
  extractApiErrorMessage,
} from "../solicitacaoUtils.js";

test("formatDateBr e formatDateTimeBr formatam datas e horários no padrão brasileiro", () => {
  assert.equal(formatDateBr("2026-12-12"), "12/12/2026");
  assert.equal(formatDateTimeBr("2026-12-12T09:45:00"), "12/12/2026 às 09:45");
  assert.equal(formatDateTimeBr(null), "—");
});

test("validateNovaSolicitacaoForm valida carrinho vazio, duplicado e válido", () => {
  assert.ok(validateNovaSolicitacaoForm([]).itens);
  assert.ok(
    validateNovaSolicitacaoForm([
      { produtoId: 1, quantidadeSolicitada: 2 },
      { produtoId: 1, quantidadeSolicitada: 3 },
    ]).itens
  );
  assert.deepEqual(
    validateNovaSolicitacaoForm([{ produtoId: 1, quantidadeSolicitada: 2 }]),
    {}
  );
});

test("buildAbrirSolicitacaoGeralPayload normaliza campos opcionais e numéricos", () => {
  const payload = buildAbrirSolicitacaoGeralPayload({
    animalId: "12",
    itens: [{ produtoId: "3", quantidadeSolicitada: "5", observacao: "  uso clinico  " }],
    observacoesMedico: "  Urgente  ",
    justificativaForaExpediente: "   ",
    justificativaReservaPessoal: "",
  });

  assert.deepEqual(payload, {
    animalId: 12,
    itens: [{ produtoId: 3, quantidadeSolicitada: 5, observacao: "uso clinico" }],
    observacoesMedico: "Urgente",
    justificativaForaExpediente: null,
    justificativaReservaPessoal: null,
  });
});

test("validateDispensacaoForm exige lote, respeita restante e exige receituário para controlados", () => {
  const itens = [
    { id: 10, produtoNome: "Amoxicilina", quantidadeRestante: 4, exigeReceituario: false },
    { id: 11, produtoNome: "Tramadol", quantidadeRestante: 2, exigeReceituario: true },
  ];

  const semNada = validateDispensacaoForm(itens, {});
  assert.equal(semNada.erros.length, 1);

  const semReceituario = validateDispensacaoForm(itens, {
    11: { loteId: 5, quantidade: 2, numeroReceituario: "" },
  });
  assert.ok(semReceituario.erros[0].includes("receituário"));

  const ok = validateDispensacaoForm(itens, {
    10: { loteId: 4, quantidade: 3, numeroReceituario: "" },
    11: { loteId: 5, quantidade: 2, numeroReceituario: "REC-9901" },
  });
  assert.equal(ok.erros.length, 0);
  assert.equal(ok.dispensacoes.length, 2);
  assert.equal(ok.dispensacoes[1].numeroReceituario, "REC-9901");
});

test("validateMotivoObrigatorio e extractApiErrorMessage funcionam corretamente", () => {
  assert.ok(validateMotivoObrigatorio("   ", "Justificativa"));
  assert.equal(validateMotivoObrigatorio("Ok"), null);
  assert.equal(
    extractApiErrorMessage({ response: { data: { message: "Saldo insuficiente" } } }, "Fallback"),
    "Saldo insuficiente"
  );
  assert.equal(extractApiErrorMessage({}, "Fallback"), "Fallback");
});
