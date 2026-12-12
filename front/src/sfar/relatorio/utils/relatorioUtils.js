export function getPeriodoPadraoRelatorio(diasAtras = 30, referencia = new Date()) {
  const format = (d) => {
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, "0");
    const dd = String(d.getDate()).padStart(2, "0");
    return `${yyyy}-${mm}-${dd}`;
  };
  const fim = new Date(referencia.getFullYear(), referencia.getMonth(), referencia.getDate());
  const inicio = new Date(fim);
  inicio.setDate(inicio.getDate() - diasAtras);
  return {
    dataInicio: format(inicio),
    dataFim: format(fim),
  };
}

export function validatePeriodoRelatorio(dataInicio, dataFim) {
  if (dataInicio && dataFim && dataInicio > dataFim) {
    return "A data inicial não pode ser posterior à data final.";
  }
  return null;
}

export function escapeCsvCell(value) {
  const str = value == null ? "" : String(value);
  if (/[;"\n\r,]/.test(str)) {
    return `"${str.replace(/"/g, '""')}"`;
  }
  return str;
}

export function buildCsvContent(headers = [], rows = []) {
  const headerLine = headers.map(escapeCsvCell).join(";");
  const dataLines = rows.map((row) => row.map(escapeCsvCell).join(";"));
  return `\uFEFF${[headerLine, ...dataLines].join("\r\n")}`;
}

export function downloadCsvFile(filename, headers, rows) {
  const csv = buildCsvContent(headers, rows);
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.setAttribute("download", filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
