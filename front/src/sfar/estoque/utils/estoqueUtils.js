export const MAX_PDF_BYTES = 10 * 1024 * 1024;

export const SITUACAO_LOTE_META = {
  DISPONIVEL: { label: "Disponível", tone: "success", icon: "circleCheck" },
  QUARENTENA: { label: "Quarentena", tone: "warning", icon: "warning" },
  VENCIDO: { label: "Vencido", tone: "danger", icon: "calendarXmark" },
  ESGOTADO: { label: "Esgotado", tone: "neutral", icon: "ban" },
};

export const TIPO_MOVIMENTACAO_META = {
  ENTRADA_NOTA: { label: "Entrada (NF)", tone: "success" },
  ENTRADA_AVULSA: { label: "Entrada Avulsa", tone: "success" },
  ENTRADA_DEVOLUCAO: { label: "Retorno Devolução", tone: "info" },
  SAIDA_DISPENSACAO: { label: "Dispensação", tone: "info" },
  SAIDA_DESCARTE: { label: "Descarte", tone: "danger" },
  SAIDA_DOACAO: { label: "Doação", tone: "purple" },
  SAIDA_PERMUTA: { label: "Permuta", tone: "purple" },
  RESERVA_KIT: { label: "Reserva Kit", tone: "warning" },
  LIBERACAO_RESERVA: { label: "Liberação Reserva", tone: "neutral" },
  AJUSTE_INVENTARIO: { label: "Ajuste Inventário", tone: "warning" },
};

export function getHojeLocalIso(date = new Date()) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

export function formatDateBr(isoDate) {
  if (!isoDate || typeof isoDate !== "string") return "—";
  const match = isoDate.match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (!match) return isoDate;
  return `${match[3]}/${match[2]}/${match[1]}`;
}

export function formatDateTimeBr(isoDateTime) {
  if (!isoDateTime || typeof isoDateTime !== "string") return "—";
  const match = isoDateTime.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/);
  if (!match) return isoDateTime;
  return `${match[3]}/${match[2]}/${match[1]} às ${match[4]}:${match[5]}`;
}

export function formatCurrencyBRL(value) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return "R$ 0,00";
  return num.toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });
}

export function validatePdfFile(file) {
  if (!file) return null;
  const name = String(file.name || "").toLowerCase();
  if (!name.endsWith(".pdf")) {
    return "Selecione um arquivo com extensão .pdf.";
  }
  if (typeof file.size === "number" && file.size > MAX_PDF_BYTES) {
    return "O arquivo PDF excede o limite máximo de 10 MB.";
  }
  return null;
}

export function validateNotaEntradaForm(form, itens = [], arquivoPdf = null) {
  const errors = {};
  if (!form.fornecedorId) errors.fornecedorId = "Selecione o fornecedor.";
  if (!String(form.numeroNotaFiscal || "").trim()) {
    errors.numeroNotaFiscal = "Informe o número da nota fiscal.";
  }
  if (!form.dataEmissao) errors.dataEmissao = "Informe a data de emissão.";
  if (!form.dataRecebimento) errors.dataRecebimento = "Informe a data de entrada.";
  if (form.dataEmissao && form.dataRecebimento && form.dataRecebimento < form.dataEmissao) {
    errors.dataRecebimento = "A data de entrada não pode ser anterior à emissão.";
  }
  if (!String(form.atesteTecnico || "").trim()) {
    errors.atesteTecnico = "Informe o ateste técnico.";
  }
  const valorTotal = Number(form.valorTotal);
  if (form.valorTotal === "" || !Number.isFinite(valorTotal) || valorTotal < 0) {
    errors.valorTotal = "Informe um valor total válido (maior ou igual a zero).";
  }

  const pdfError = validatePdfFile(arquivoPdf);
  if (pdfError) {
    errors.arquivoPdf = pdfError;
  }

  if (!Array.isArray(itens) || itens.length === 0) {
    errors.itens = "Adicione ao menos um item/lote na nota fiscal.";
  } else {
    const itemInvalido = itens.find(
      (item) =>
        !item.produtoId ||
        !String(item.numeroLote || "").trim() ||
        !String(item.fabricante || "").trim() ||
        !item.dataValidade ||
        !Number.isInteger(Number(item.quantidade)) ||
        Number(item.quantidade) <= 0 ||
        item.valorUnitarioCompra === "" ||
        Number(item.valorUnitarioCompra) < 0
    );
    if (itemInvalido) {
      errors.itens =
        "Preencha todos os campos obrigatórios dos itens (produto, lote, fabricante, validade, quantidade > 0 e valor unitário).";
    }
  }

  return errors;
}

export function buildNotaEntradaPayload(form, itens = []) {
  return {
    fornecedorId: Number(form.fornecedorId),
    numeroNotaFiscal: String(form.numeroNotaFiscal || "").trim(),
    serie: String(form.serie || "").trim(),
    dataEmissao: form.dataEmissao,
    dataRecebimento: form.dataRecebimento,
    valorTotal: Number(Number(form.valorTotal).toFixed(2)),
    processoVinculado: String(form.processoVinculado || "").trim() || null,
    atesteTecnico: String(form.atesteTecnico || "").trim(),
    observacao: String(form.observacao || "").trim() || null,
    itens: itens.map((item) => ({
      produtoId: Number(item.produtoId),
      numeroLote: String(item.numeroLote || "").trim(),
      fabricante: String(item.fabricante || "").trim(),
      dataFabricacao: item.dataFabricacao || null,
      dataValidade: item.dataValidade,
      quantidade: Number(item.quantidade),
      valorUnitarioCompra: Number(Number(item.valorUnitarioCompra).toFixed(2)),
      localizacaoArmazenamento: String(item.localizacaoArmazenamento || "").trim() || null,
    })),
  };
}

export function validateEntradaAvulsaForm(form) {
  const errors = {};
  if (!form.produtoId) errors.produtoId = "Selecione um produto.";
  if (!String(form.numeroLote || "").trim()) errors.numeroLote = "Informe o número do lote.";
  if (!String(form.fabricante || "").trim()) errors.fabricante = "Informe o fabricante.";
  if (!form.dataValidade) errors.dataValidade = "Informe a data de validade.";
  if (form.dataFabricacao && form.dataValidade && form.dataFabricacao > form.dataValidade) {
    errors.dataFabricacao = "Data de fabricação não pode ser posterior à validade.";
  }
  const qtd = Number(form.quantidade);
  if (!Number.isInteger(qtd) || qtd <= 0) {
    errors.quantidade = "Informe uma quantidade inteira maior que zero.";
  }
  const valor = Number(form.valorUnitarioCompra);
  if (form.valorUnitarioCompra === "" || !Number.isFinite(valor) || valor < 0) {
    errors.valorUnitarioCompra = "Informe um valor unitário válido.";
  }
  if (!String(form.motivo || "").trim()) {
    errors.motivo = "Informe o motivo da entrada avulsa.";
  }
  return errors;
}

export function validateAjusteInventarioForm(form, saldoAtual) {
  const errors = {};
  const novoSaldo = Number(form.novoSaldo);
  if (form.novoSaldo === "" || !Number.isInteger(novoSaldo) || novoSaldo < 0) {
    errors.novoSaldo = "Informe um saldo inteiro maior ou igual a zero.";
  } else if (novoSaldo === Number(saldoAtual)) {
    errors.novoSaldo = "O novo saldo deve ser diferente do saldo atual.";
  }
  if (!String(form.justificativa || "").trim()) {
    errors.justificativa = "Informe a justificativa do ajuste.";
  }
  return errors;
}

export function validateBaixaEspecialForm(form, saldoAtual) {
  const errors = {};
  if (!form.tipoBaixa) errors.tipoBaixa = "Selecione o tipo de baixa.";
  const qtd = Number(form.quantidade);
  if (!Number.isInteger(qtd) || qtd <= 0) {
    errors.quantidade = "Informe uma quantidade maior que zero.";
  } else if (qtd > Number(saldoAtual)) {
    errors.quantidade = `Quantidade excede o saldo disponível (${saldoAtual}).`;
  }
  if (!String(form.justificativa || "").trim()) {
    errors.justificativa = "Informe a justificativa obrigatória da baixa.";
  }
  return errors;
}

export function validateAtualizarNotaEntradaForm(form) {
  const errors = {};
  if (!form?.fornecedorId) errors.fornecedorId = "Selecione o fornecedor.";
  if (!String(form?.numeroNotaFiscal || "").trim()) {
    errors.numeroNotaFiscal = "Informe o número da nota fiscal.";
  }
  if (!form?.dataEmissao) errors.dataEmissao = "Informe a data de emissão.";
  if (!form?.dataRecebimento) errors.dataRecebimento = "Informe a data de recebimento.";
  if (form?.dataEmissao && form?.dataRecebimento && form.dataRecebimento < form.dataEmissao) {
    errors.dataRecebimento = "A data de recebimento não pode ser anterior à data de emissão.";
  }
  const valor = Number(form?.valorTotal);
  if (form?.valorTotal === "" || form?.valorTotal === null || Number.isNaN(valor) || valor < 0) {
    errors.valorTotal = "Informe um valor total maior ou igual a zero.";
  }
  if (!String(form?.atesteTecnico || "").trim()) {
    errors.atesteTecnico = "Informe o ateste técnico.";
  }
  return errors;
}

export function buildAtualizarNotaEntradaPayload(form) {
  const processo = String(form?.processoVinculado || "").trim();
  const observacao = String(form?.observacao || "").trim();
  return {
    fornecedorId: Number(form.fornecedorId),
    numeroNotaFiscal: String(form.numeroNotaFiscal || "").trim(),
    serie: String(form.serie || "").trim(),
    dataEmissao: form.dataEmissao,
    dataRecebimento: form.dataRecebimento,
    valorTotal: Number(form.valorTotal),
    processoVinculado: processo || null,
    atesteTecnico: String(form.atesteTecnico || "").trim(),
    observacao: observacao || null,
  };
}

export function extractApiErrorMessage(error, fallbackMessage) {
  const data = error?.response?.data;
  if (typeof data === "string" && data.trim()) return data.trim();
  if (data?.message && typeof data.message === "string") return data.message;
  if (data?.errors && typeof data.errors === "object") {
    const first = Object.values(data.errors).find((v) => typeof v === "string" && v.trim());
    if (first) return first;
  }
  return fallbackMessage;
}
