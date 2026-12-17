import test from "node:test";
import assert from "node:assert/strict";
import {
  buildAtualizarConfiguracaoPayload,
  buildCriarFeriadoPayload,
  formatDateLocalBr,
  formatHoraPtBr,
  formatPeriodoFeriadoBr,
  normalizeTimeInput,
  validateConfiguracaoSfarForm,
  validateFeriadoSfarForm,
} from "../configuracaoSfarUtils.js";

test("formatadores de hora e data funcionam sem conversao UTC", () => {
  assert.equal(normalizeTimeInput("07:30:00"), "07:30");
  assert.equal(formatHoraPtBr("16:30:00"), "16h30");
  assert.equal(formatDateLocalBr("2026-06-24"), "24/06/2026");
});

test("validateConfiguracaoSfarForm rejeita horarios invertidos, kit fora do expediente e faixas invalidas", () => {
  const erros = validateConfiguracaoSfarForm({
    inicioManha: "12:00",
    fimManha: "08:00",
    inicioTarde: "13:00",
    fimTarde: "16:30",
    janelaKitInicio: "07:00",
    janelaKitFim: "17:00",
    diasUteisRetirada: 0,
    diasUteisProrrogacaoRetirada: 40,
    horasUteisContingencia: 6,
    horasAntecedenciaKit: 200,
    diasUteisDevolucaoKit: 0,
    diasAlertaVencimento: 2,
    diasItemOcioso: 5,
  });

  assert.ok(erros.fimManha);
  assert.ok(erros.janelaKitInicio);
  assert.ok(erros.diasUteisRetirada);
  assert.ok(erros.diasUteisProrrogacaoRetirada);
  assert.ok(erros.horasUteisContingencia);
  assert.ok(erros.horasAntecedenciaKit);
  assert.ok(erros.diasUteisDevolucaoKit);
  assert.ok(erros.diasAlertaVencimento);
  assert.ok(erros.diasItemOcioso);

  const valid = {
    inicioManha: "08:00:00",
    fimManha: "12:00:00",
    inicioTarde: "13:30:00",
    fimTarde: "17:00:00",
    janelaKitInicio: "08:30:00",
    janelaKitFim: "15:30:00",
    diasUteisRetirada: "5",
    diasUteisProrrogacaoRetirada: "3",
    horasUteisContingencia: "48",
    horasAntecedenciaKit: "24",
    diasUteisDevolucaoKit: "4",
    diasAlertaVencimento: "45",
    diasItemOcioso: "120",
  };
  assert.deepEqual(validateConfiguracaoSfarForm(valid), {});

  const payload = buildAtualizarConfiguracaoPayload(valid);
  assert.equal(payload.inicioManha, "08:00");
  assert.equal(payload.diasUteisRetirada, 5);
  assert.equal(payload.diasAlertaVencimento, 45);
});

test("validateFeriadoSfarForm e buildCriarFeriadoPayload validam e normalizam feriado ou período", () => {
  const erros = validateFeriadoSfarForm({ data: "", descricao: "   " });
  assert.ok(erros.data);
  assert.ok(erros.descricao);

  const erroInvertido = validateFeriadoSfarForm({
    data: "2026-12-28",
    dataFim: "2026-12-20",
    descricao: "Recesso",
  });
  assert.ok(erroInvertido.dataFim);

  const ok = validateFeriadoSfarForm({
    data: "2026-06-24",
    descricao: "São João",
    recorrenteAnual: true,
  });
  assert.deepEqual(ok, {});
  assert.deepEqual(
    buildCriarFeriadoPayload({
      data: "2026-06-24",
      descricao: "  São João  ",
      recorrenteAnual: true,
    }),
    {
      data: "2026-06-24",
      dataFim: "2026-06-24",
      descricao: "São João",
      recorrenteAnual: true,
    }
  );
  assert.equal(formatPeriodoFeriadoBr("2026-12-24", "2026-12-31"), "24/12/2026 a 31/12/2026");
  assert.equal(formatPeriodoFeriadoBr("2026-06-24", "2026-06-24"), "24/06/2026");
});
