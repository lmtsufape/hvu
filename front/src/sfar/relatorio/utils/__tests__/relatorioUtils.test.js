import test from "node:test";
import assert from "node:assert/strict";
import {
  getPeriodoPadraoRelatorio,
  validatePeriodoRelatorio,
  escapeCsvCell,
  buildCsvContent,
} from "../relatorioUtils.js";

test("getPeriodoPadraoRelatorio calcula datas locais sem recuo UTC", () => {
  const ref = new Date(2026, 5, 15, 22, 30, 0);
  const periodo = getPeriodoPadraoRelatorio(10, ref);
  assert.equal(periodo.dataFim, "2026-06-15");
  assert.equal(periodo.dataInicio, "2026-06-05");
});

test("validatePeriodoRelatorio rejeita data inicial maior que final", () => {
  assert.ok(validatePeriodoRelatorio("2026-06-20", "2026-06-10"));
  assert.equal(validatePeriodoRelatorio("2026-06-01", "2026-06-10"), null);
});

test("buildCsvContent aplica BOM UTF-8 e escapa delimitadores", () => {
  assert.equal(escapeCsvCell('Item; "A"'), '"Item; ""A"""');
  const csv = buildCsvContent(["Protocolo", "Médico"], [["SFAR-2026-0001", "Dr. Carlos"]]);
  assert.ok(csv.startsWith("\uFEFFProtocolo;Médico\r\nSFAR-2026-0001;Dr. Carlos"));
});
