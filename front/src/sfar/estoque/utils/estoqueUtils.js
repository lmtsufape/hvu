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

export function parseNumeroDecimal(value) {
  if (value === null || value === undefined || String(value).trim() === "") {
    return NaN;
  }
  return Number(String(value).trim().replace(",", "."));
}

export function formatQtd(value) {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return "0";
  if (Number.isInteger(num)) return String(num);
  return num.toLocaleString("pt-BR", {
    minimumFractionDigits: 0,
    maximumFractionDigits: 3,
  });
}

export function formatSaldoLoteResumo(lote) {
  if (!lote) return "—";
  if (lote.fracionavel && Number(lote.conteudoPorUnidade) > 0) {
    const unCont = lote.unidadeConteudo || "mL";
    const cap = formatQtd(lote.conteudoPorUnidade);
    const total = formatQtd(lote.saldoTotalConteudo ?? 0);
    const aberto = Number(lote.conteudoAbertoAtual ?? 0);
    const fechados = Number(lote.quantidadeAtual ?? 0);
    const unEmb = lote.unidadeMedida || "un.";
    if (aberto > 0) {
      return `${total} ${unCont} (${fechados} ${unEmb} × ${cap} ${unCont} + ${formatQtd(aberto)} ${unCont} aberto)`;
    }
    return `${total} ${unCont} (${fechados} ${unEmb} × ${cap} ${unCont})`;
  }
  return `${formatQtd(lote.quantidadeAtual)} ${lote.unidadeMedida || ""}`.trim();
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
    const itemInvalido = itens.find((item) => {
      const capInformada = String(item.conteudoPorUnidade ?? "").trim() !== "";
      const capNum = capInformada ? parseNumeroDecimal(item.conteudoPorUnidade) : null;
      return (
        !item.produtoId ||
        !String(item.numeroLote || "").trim() ||
        !String(item.fabricante || "").trim() ||
        !item.dataValidade ||
        !Number.isInteger(Number(item.quantidade)) ||
        Number(item.quantidade) <= 0 ||
        item.valorUnitarioCompra === "" ||
        Number(item.valorUnitarioCompra) < 0 ||
        (capInformada && (!Number.isFinite(capNum) || capNum <= 0))
      );
    });
    if (itemInvalido) {
      errors.itens =
        "Preencha todos os campos obrigatórios dos itens (produto, lote, fabricante, validade, quantidade > 0, valor unitário e conteúdo por frasco válido quando aplicável).";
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
    itens: itens.map((item) => {
      const capRaw = String(item.conteudoPorUnidade ?? "").trim();
      const cap = capRaw !== "" ? parseNumeroDecimal(capRaw) : null;
      const unCont = String(item.unidadeConteudo || "").trim() || null;
      const base = {
        produtoId: Number(item.produtoId),
        numeroLote: String(item.numeroLote || "").trim(),
        fabricante: String(item.fabricante || "").trim(),
        dataFabricacao: item.dataFabricacao || null,
        dataValidade: item.dataValidade,
        quantidade: Number(item.quantidade),
        valorUnitarioCompra: Number(Number(item.valorUnitarioCompra).toFixed(2)),
        localizacaoArmazenamento: String(item.localizacaoArmazenamento || "").trim() || null,
      };
      if (cap !== null && Number.isFinite(cap) && cap > 0) {
        base.conteudoPorUnidade = cap;
        base.unidadeConteudo = unCont || "mL";
      }
      return base;
    }),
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
  if (String(form.conteudoPorUnidade ?? "").trim() !== "") {
    const cap = parseNumeroDecimal(form.conteudoPorUnidade);
    if (!Number.isFinite(cap) || cap <= 0) {
      errors.conteudoPorUnidade = "Informe um conteúdo por frasco/unidade maior que zero.";
    }
  }
  if (!String(form.motivo || "").trim()) {
    errors.motivo = "Informe o motivo da entrada avulsa.";
  }
  return errors;
}

export function validateAjusteInventarioForm(form, saldoAtual, lote = null) {
  const errors = {};
  const novoSaldo = Number(form.novoSaldo);
  const fracionavel = Boolean(lote?.fracionavel);

  if (form.novoSaldo === "" || !Number.isInteger(novoSaldo) || novoSaldo < 0) {
    errors.novoSaldo = "Informe um saldo inteiro maior ou igual a zero.";
  }

  if (fracionavel) {
    const capRaw = String(form.novoConteudoPorUnidade ?? "").trim();
    const cap = capRaw !== "" ? parseNumeroDecimal(capRaw) : Number(lote.conteudoPorUnidade);
    if (!Number.isFinite(cap) || cap <= 0) {
      errors.novoConteudoPorUnidade = "Conteúdo por frasco deve ser maior que zero.";
    }

    const abertoRaw = String(form.novoConteudoAberto ?? "").trim();
    const aberto = abertoRaw === "" ? 0 : parseNumeroDecimal(abertoRaw);
    if (!Number.isFinite(aberto) || aberto < 0) {
      errors.novoConteudoAberto = "Informe um valor maior ou igual a zero para o frasco aberto.";
    } else if (Number.isFinite(cap) && cap > 0 && aberto >= cap) {
      errors.novoConteudoAberto = `O saldo aberto deve ser menor que 1 frasco (${formatQtd(cap)} ${lote.unidadeConteudo || "mL"}).`;
    }

    const mudouFechados = novoSaldo !== Number(lote.quantidadeAtual);
    const mudouAberto = Math.abs(aberto - Number(lote.conteudoAbertoAtual ?? 0)) > 0.0001;
    const mudouCap = Math.abs(cap - Number(lote.conteudoPorUnidade ?? 0)) > 0.0001;
    if (!errors.novoSaldo && !errors.novoConteudoAberto && !errors.novoConteudoPorUnidade && !mudouFechados && !mudouAberto && !mudouCap) {
      errors.novoSaldo = "Altere os frascos fechados, o saldo do frasco aberto ou o conteúdo por frasco.";
    }
  } else if (!errors.novoSaldo && novoSaldo === Number(saldoAtual)) {
    errors.novoSaldo = "O novo saldo deve ser diferente do saldo atual.";
  }

  if (!String(form.justificativa || "").trim()) {
    errors.justificativa = "Informe a justificativa do ajuste.";
  }
  return errors;
}

export function validateBaixaEspecialForm(form, saldoAtual, fracionavel = false) {
  const errors = {};
  if (!form.tipoBaixa) errors.tipoBaixa = "Selecione o tipo de baixa.";
  const qtd = parseNumeroDecimal(form.quantidade);
  const saldoNum = Number(saldoAtual);
  if (!Number.isFinite(qtd) || qtd <= 0) {
    errors.quantidade = "Informe uma quantidade maior que zero.";
  } else if (!fracionavel && !Number.isInteger(qtd)) {
    errors.quantidade = "Informe uma quantidade inteira maior que zero.";
  } else if (qtd > saldoNum + 0.0001) {
    errors.quantidade = `Quantidade excede o saldo disponível (${formatQtd(saldoNum)}).`;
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
