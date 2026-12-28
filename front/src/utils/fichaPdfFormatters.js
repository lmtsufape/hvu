function isValidCalendarDate(year, month, day) {
  if (!Number.isInteger(year) || !Number.isInteger(month) || !Number.isInteger(day)) {
    return false;
  }
  if (month < 1 || month > 12 || day < 1 || day > 31) {
    return false;
  }
  const date = new Date(year, month - 1, day);
  return (
    date.getFullYear() === year &&
    date.getMonth() === month - 1 &&
    date.getDate() === day
  );
}

function formatarCrmv(crmv) {
  if (crmv === null || crmv === undefined) return "";
  const texto = String(crmv).trim();
  if (!texto) return "";
  if (/^crmv(?=$|[\s\-/:.])/i.test(texto)) {
    return texto;
  }
  return `CRMV ${texto}`;
}

function formatarDataOpcionalFicha(data) {
  if (data === null || data === undefined) return "";

  if (data instanceof Date) {
    if (Number.isNaN(data.getTime())) return "";
    const dd = String(data.getDate()).padStart(2, "0");
    const mm = String(data.getMonth() + 1).padStart(2, "0");
    const yyyy = String(data.getFullYear());
    return `${dd}/${mm}/${yyyy}`;
  }

  const texto = String(data).trim();
  if (!texto) return "";

  const isoMatch = /^(\d{4})-(\d{2})-(\d{2})(?:$|T|\s)/.exec(texto);
  if (isoMatch) {
    const year = Number(isoMatch[1]);
    const month = Number(isoMatch[2]);
    const day = Number(isoMatch[3]);
    if (!isValidCalendarDate(year, month, day)) return "";
    return `${isoMatch[3]}/${isoMatch[2]}/${isoMatch[1]}`;
  }

  const brMatch = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(texto);
  if (brMatch) {
    const day = Number(brMatch[1]);
    const month = Number(brMatch[2]);
    const year = Number(brMatch[3]);
    if (!isValidCalendarDate(year, month, day)) return "";
    return `${brMatch[1]}/${brMatch[2]}/${brMatch[3]}`;
  }

  return "";
}

function formatarProfilaxiaPdf(detalhes, flagKey) {
  if (!detalhes || detalhes[flagKey] !== "Sim") return "Não";
  const produto = String(detalhes.produto || "").trim();
  const dataFormatada = formatarDataOpcionalFicha(detalhes.data);
  if (produto && dataFormatada) return `${produto} em ${dataFormatada}`;
  if (produto) return produto;
  if (dataFormatada) return `Sim em ${dataFormatada}`;
  return "Sim";
}

module.exports = {
  formatarCrmv,
  formatarDataOpcionalFicha,
  formatarProfilaxiaPdf,
};
