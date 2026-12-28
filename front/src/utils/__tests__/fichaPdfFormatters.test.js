const test = require("node:test");
const assert = require("node:assert/strict");

const {
  formatarCrmv,
  formatarDataOpcionalFicha,
  formatarProfilaxiaPdf,
} = require("../fichaPdfFormatters");

test("formatarCrmv não duplica prefixo CRMV quando já presente", () => {
  assert.equal(formatarCrmv("CRMV-PE 12345"), "CRMV-PE 12345");
  assert.equal(formatarCrmv("CRMV 9876"), "CRMV 9876");
  assert.equal(formatarCrmv("  crmv-pe 4321  "), "crmv-pe 4321");
  assert.equal(formatarCrmv("CRMV/PE 555"), "CRMV/PE 555");
});

test("formatarCrmv adiciona prefixo CRMV quando ausente e trata vazios", () => {
  assert.equal(formatarCrmv("12345-PE"), "CRMV 12345-PE");
  assert.equal(formatarCrmv("9876"), "CRMV 9876");
  assert.equal(formatarCrmv(""), "");
  assert.equal(formatarCrmv("   "), "");
  assert.equal(formatarCrmv(null), "");
  assert.equal(formatarCrmv(undefined), "");
});

test("formatarDataOpcionalFicha formata datas válidas em DD/MM/YYYY sem deslocamento de fuso", () => {
  assert.equal(formatarDataOpcionalFicha("2025-05-01"), "01/05/2025");
  assert.equal(formatarDataOpcionalFicha("2025-12-31T00:00:00"), "31/12/2025");
  assert.equal(formatarDataOpcionalFicha("15/08/2024"), "15/08/2024");
  assert.equal(formatarDataOpcionalFicha(new Date(2025, 0, 9)), "09/01/2025");
});

test("formatarDataOpcionalFicha retorna string vazia para valores vazios ou inválidos", () => {
  assert.equal(formatarDataOpcionalFicha(""), "");
  assert.equal(formatarDataOpcionalFicha("   "), "");
  assert.equal(formatarDataOpcionalFicha(null), "");
  assert.equal(formatarDataOpcionalFicha(undefined), "");
  assert.equal(formatarDataOpcionalFicha("Invalid date"), "");
  assert.equal(formatarDataOpcionalFicha("2025-02-30"), "");
  assert.equal(formatarDataOpcionalFicha("32/13/2025"), "");
  assert.equal(formatarDataOpcionalFicha(new Date("invalid")), "");
});

test("formatarProfilaxiaPdf nunca produz Invalid date", () => {
  assert.equal(
    formatarProfilaxiaPdf(
      { vermifugacao: "Sim", produto: "Drontal", data: "2025-04-10" },
      "vermifugacao"
    ),
    "Drontal em 10/04/2025"
  );
  assert.equal(
    formatarProfilaxiaPdf(
      { vermifugacao: "Sim", produto: "Drontal", data: "" },
      "vermifugacao"
    ),
    "Drontal"
  );
  assert.equal(
    formatarProfilaxiaPdf(
      { ectoparasitos: "Sim", produto: "", data: "invalid" },
      "ectoparasitos"
    ),
    "Sim"
  );
  assert.equal(
    formatarProfilaxiaPdf(
      { ectoparasitos: "Sim", produto: "", data: "2025-06-05" },
      "ectoparasitos"
    ),
    "Sim em 05/06/2025"
  );
  assert.equal(
    formatarProfilaxiaPdf({ ectoparasitos: "Não" }, "ectoparasitos"),
    "Não"
  );
  assert.equal(formatarProfilaxiaPdf(null, "ectoparasitos"), "Não");
});
