import test from "node:test";
import assert from "node:assert/strict";
import {
  OUTRO_SETOR_VALUE,
  resolverSetorFinal,
  mergeSetoresSugestoes,
  buildPacienteAvulsoDadosPayload,
  formatDateBr,
  formatDateTimeBr,
  validateNovaSolicitacaoForm,
  validateContingenciaForm,
  validateKitCirurgicoForm,
  validateConferenciaDevolucaoForm,
  buildAbrirSolicitacaoGeralPayload,
  validateDispensacaoForm,
  validateMotivoObrigatorio,
  extractApiErrorMessage,
  getDataLocalInput,
  formatLoteOptionLabel,
  formatQtdSolicitacao,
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

test("buildAbrirSolicitacaoGeralPayload normaliza campos opcionais, setor e numéricos", () => {
  const payload = buildAbrirSolicitacaoGeralPayload({
    animalId: "12",
    setor: "  Centro Cirúrgico  ",
    itens: [{ produtoId: "3", quantidadeSolicitada: "5", observacao: "  uso clinico  " }],
    observacoesMedico: "  Urgente  ",
    justificativaForaExpediente: "   ",
    justificativaReservaPessoal: "",
  });

  assert.deepEqual(payload, {
    animalId: 12,
    pacienteAvulso: null,
    pacienteAvulsoDados: null,
    setor: "Centro Cirúrgico",
    itens: [{ produtoId: 3, quantidadeSolicitada: 5, observacao: "uso clinico" }],
    observacoesMedico: "Urgente",
    justificativaForaExpediente: null,
    justificativaReservaPessoal: null,
  });

  const payloadAvulso = buildAbrirSolicitacaoGeralPayload({
    animalId: null,
    pacienteAvulso: null,
    pacienteAvulsoDados: {
      nome: "  Thor Avulso ",
      especie: "Canina",
      peso: "14,5",
      alergias: "  Dipirona  ",
    },
    setor: "Aula Prática",
    itens: [{ produtoId: "3", quantidadeSolicitada: "2", observacao: "" }],
    observacoesMedico: "",
  });
  assert.equal(payloadAvulso.animalId, null);
  assert.equal(payloadAvulso.pacienteAvulsoDados.nome, "Thor Avulso");
  assert.equal(payloadAvulso.pacienteAvulsoDados.peso, 14.5);
  assert.equal(payloadAvulso.pacienteAvulsoDados.alergias, "Dipirona");
  assert.equal(buildPacienteAvulsoDadosPayload({ nome: "  ", peso: "" }), null);
  assert.ok(mergeSetoresSugestoes(["Aula Prática", "Ambulatório"]).includes("Aula Prática"));

  assert.equal(resolverSetorFinal("Ambulatório", ""), "Ambulatório");
  assert.equal(resolverSetorFinal(OUTRO_SETOR_VALUE, "  UTI Felina  "), "UTI Felina");
  assert.equal(resolverSetorFinal(OUTRO_SETOR_VALUE, "   "), null);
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

test("validateContingenciaForm exige motivo, justificativa e itens", () => {
  const err = validateContingenciaForm({ motivoContingencia: "", justificativaContingencia: "", itens: [] });
  assert.ok(err.motivoContingencia);
  assert.ok(err.justificativaContingencia);
  assert.ok(err.itens);

  const ok = validateContingenciaForm({
    motivoContingencia: "Urgência assistencial",
    justificativaContingencia: "Atendimento imediato",
    itens: [{ produtoId: 1, quantidadeSolicitada: 2 }],
  });
  assert.deepEqual(ok, {});
});

test("validateKitCirurgicoForm valida antecedência de 24h e urgência justificada", () => {
  const agora = new Date(2026, 5, 15, 9, 0, 0);
  const semJust = validateKitCirurgicoForm({
    dataProcedimento: "2026-06-15",
    horaProcedimento: "15:00",
    urgenciaKit: false,
    justificativaUrgenciaKit: "",
    itens: [{ produtoId: 1, quantidadeSolicitada: 1 }],
    agora,
  });
  assert.equal(semJust.exigeUrgencia, true);
  assert.ok(semJust.errors.justificativaUrgenciaKit);

  const com24h = validateKitCirurgicoForm({
    dataProcedimento: "2026-06-17",
    horaProcedimento: "10:00",
    urgenciaKit: false,
    justificativaUrgenciaKit: "",
    itens: [{ produtoId: 1, quantidadeSolicitada: 1 }],
    agora,
  });
  assert.equal(com24h.exigeUrgencia, false);
  assert.deepEqual(com24h.errors, {});
});

test("validateConferenciaDevolucaoForm valida receituário em controlado e justificativa em descarte", () => {
  const resErro = validateConferenciaDevolucaoForm([
    {
      itemSolicitacaoId: 1,
      loteId: 10,
      produtoNome: "Cetamina",
      exigeReceituario: true,
      destinacao: "BAIXA_USO",
      quantidade: 1,
      numeroReceituario: "",
      justificativa: "",
    },
    {
      itemSolicitacaoId: 2,
      loteId: 11,
      produtoNome: "Fio",
      exigeReceituario: false,
      destinacao: "DESCARTE_AVARIA",
      quantidade: 1,
      numeroReceituario: "",
      justificativa: "",
    },
  ]);
  assert.equal(resErro.erros.length, 2);

  const resOk = validateConferenciaDevolucaoForm([
    {
      itemSolicitacaoId: 1,
      loteId: 10,
      produtoNome: "Cetamina",
      exigeReceituario: true,
      destinacao: "BAIXA_USO",
      quantidade: 1,
      numeroReceituario: "REC-344",
      justificativa: "",
    },
  ]);
  assert.equal(resOk.erros.length, 0);
  assert.equal(resOk.itens.length, 1);
  assert.match(getDataLocalInput(0), /^\d{4}-\d{2}-\d{2}$/);
});

test("validação de solicitação/dispensação e rótulo de lote suportam itens fracionáveis em mL", () => {
  // Não fracionável rejeita decimal
  assert.ok(
    validateNovaSolicitacaoForm([{ produtoId: 1, quantidadeSolicitada: "2.5", fracionavel: false }]).itens
  );
  // Fracionável aceita decimal com vírgula ou ponto
  assert.deepEqual(
    validateNovaSolicitacaoForm([{ produtoId: 1, quantidadeSolicitada: "5,5", fracionavel: true }]),
    {}
  );

  const dispFrac = validateDispensacaoForm(
    [{ id: 1, produtoNome: "Dipirona", quantidadeRestante: 5, fracionavel: true, exigeReceituario: false }],
    { 1: { loteId: 9, quantidade: "2,5", numeroReceituario: "" } }
  );
  assert.equal(dispFrac.erros.length, 0);
  assert.equal(dispFrac.dispensacoes[0].quantidadeDispensada, 2.5);

  const label = formatLoteOptionLabel({
    numeroLote: "L-10",
    dataValidade: "2027-06-30",
    quantidadeAtual: 2,
    conteudoPorUnidade: 10,
    unidadeConteudo: "mL",
    conteudoAbertoAtual: 5,
    saldoTotalConteudo: 25,
  });
  assert.ok(label.includes("25 mL"));
  assert.ok(label.includes("1 aberto (5 mL) + 2 fechado(s) de 10 mL"));
  assert.equal(formatQtdSolicitacao(2.5), "2,5");
});
