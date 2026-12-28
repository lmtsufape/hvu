import { jsPDF } from "jspdf";
import {
  CATEGORIA_SOLICITACAO_META,
  DESTINACAO_ITEM_META,
  STATUS_SOLICITACAO_META,
  formatDateBr,
  formatDateTimeBr,
  formatQtdSolicitacao,
} from "./solicitacaoUtils";

const MARGIN_X = 14;
const PAGE_WIDTH = 210;
const CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2; // 182 mm (A4 portrait)
const PAGE_BOTTOM = 280;

function formatAgoraBr() {
  const agora = new Date();
  const dd = String(agora.getDate()).padStart(2, "0");
  const mm = String(agora.getMonth() + 1).padStart(2, "0");
  const yyyy = agora.getFullYear();
  const hh = String(agora.getHours()).padStart(2, "0");
  const min = String(agora.getMinutes()).padStart(2, "0");
  return `${dd}/${mm}/${yyyy} às ${hh}:${min}`;
}

function addHeader(doc, titulo, protocolo) {
  doc.setFillColor(50, 112, 83);
  doc.rect(0, 0, PAGE_WIDTH, 22, "F");
  doc.setTextColor(255, 255, 255);
  doc.setFont("helvetica", "bold");
  doc.setFontSize(12);
  doc.text("HVU / UFAPE — Farmácia Hospitalar (SFAR)", MARGIN_X, 9.5);
  doc.setFont("helvetica", "normal");
  doc.setFontSize(9.5);
  const subtituloLinhas = doc.splitTextToSize(`${titulo} · Protocolo ${protocolo}`, CONTENT_WIDTH);
  doc.text(subtituloLinhas[0] || "", MARGIN_X, 16.5);
  doc.setTextColor(31, 41, 55);
}

function addPageNumbers(doc, emitidoEm) {
  const totalPages = doc.internal.getNumberOfPages();
  for (let i = 1; i <= totalPages; i += 1) {
    doc.setPage(i);
    doc.setDrawColor(220, 226, 223);
    doc.line(MARGIN_X, 286, PAGE_WIDTH - MARGIN_X, 286);
    doc.setFont("helvetica", "normal");
    doc.setFontSize(8);
    doc.setTextColor(107, 114, 128);
    doc.text(`Emitido pelo GestãoHVU (SFAR) em ${emitidoEm}`, MARGIN_X, 291);
    doc.text(`Página ${i} de ${totalPages}`, PAGE_WIDTH - MARGIN_X, 291, { align: "right" });
  }
}

function ensureSpace(doc, y, needed, titulo, protocolo) {
  if (y + needed > PAGE_BOTTOM) {
    doc.addPage("a4", "portrait");
    addHeader(doc, titulo, protocolo);
    return 30;
  }
  return y;
}

function drawSectionTitle(doc, y, label, titulo, protocolo) {
  let cursor = ensureSpace(doc, y + 2, 12, titulo, protocolo);
  doc.setFillColor(238, 248, 243);
  doc.rect(MARGIN_X, cursor - 4.5, CONTENT_WIDTH, 7.2, "F");
  doc.setFont("helvetica", "bold");
  doc.setFontSize(10);
  doc.setTextColor(40, 91, 67);
  doc.text(label, MARGIN_X + 2.5, cursor + 0.3);
  doc.setFont("helvetica", "normal");
  doc.setTextColor(31, 41, 55);
  doc.setFontSize(9);
  return cursor + 7.5;
}

function drawTwoColumnPair(doc, y, leftLabel, leftValue, rightLabel, rightValue, titulo, protocolo) {
  const colWidth = 88;
  const leftText = `${leftLabel}: ${leftValue || "—"}`;
  const rightText = rightLabel ? `${rightLabel}: ${rightValue || "—"}` : "";

  doc.setFont("helvetica", "normal");
  doc.setFontSize(9);
  const leftLines = doc.splitTextToSize(leftText, colWidth);
  const rightLines = rightText ? doc.splitTextToSize(rightText, colWidth) : [];
  const maxLines = Math.max(leftLines.length, rightLines.length, 1);
  const blockHeight = maxLines * 4.6 + 1.5;

  const cursor = ensureSpace(doc, y, blockHeight, titulo, protocolo);
  doc.text(leftLines, MARGIN_X, cursor);
  if (rightLines.length > 0) {
    doc.text(rightLines, MARGIN_X + colWidth + 6, cursor);
  }
  return cursor + blockHeight;
}

function drawFullLine(doc, y, text, titulo, protocolo, indent = 0, bold = false) {
  doc.setFont("helvetica", bold ? "bold" : "normal");
  doc.setFontSize(9);
  const lines = doc.splitTextToSize(String(text || ""), CONTENT_WIDTH - indent);
  const height = lines.length * 4.5 + 1.4;
  const cursor = ensureSpace(doc, y, height, titulo, protocolo);
  doc.text(lines, MARGIN_X + indent, cursor);
  doc.setFont("helvetica", "normal");
  return cursor + height;
}

function drawWrappedTable(doc, y, columns, rows, titulo, protocolo) {
  const headerHeight = 7;

  const drawHeader = (startY) => {
    doc.setFillColor(243, 246, 244);
    doc.setDrawColor(209, 213, 219);
    doc.rect(MARGIN_X, startY, CONTENT_WIDTH, headerHeight, "FD");
    doc.setFont("helvetica", "bold");
    doc.setFontSize(8.5);
    doc.setTextColor(31, 41, 55);
    let x = MARGIN_X;
    columns.forEach((col) => {
      doc.text(col.label, x + 2, startY + 4.7);
      x += col.width;
    });
    doc.setFont("helvetica", "normal");
    return startY + headerHeight;
  };

  let cursor = ensureSpace(doc, y, headerHeight + 10, titulo, protocolo);
  cursor = drawHeader(cursor);

  doc.setFont("helvetica", "normal");
  doc.setFontSize(8.5);

  rows.forEach((rowCells) => {
    const wrappedCols = columns.map((col, idx) =>
      doc.splitTextToSize(String(rowCells[idx] ?? "—"), col.width - 3.5)
    );
    const maxLines = Math.max(...wrappedCols.map((arr) => arr.length), 1);
    const rowHeight = maxLines * 4.2 + 3.2;

    if (cursor + rowHeight > PAGE_BOTTOM) {
      doc.addPage("a4", "portrait");
      addHeader(doc, titulo, protocolo);
      cursor = drawHeader(28);
      doc.setFont("helvetica", "normal");
      doc.setFontSize(8.5);
    }

    doc.setDrawColor(229, 231, 235);
    doc.rect(MARGIN_X, cursor, CONTENT_WIDTH, rowHeight, "S");

    let x = MARGIN_X;
    columns.forEach((col, idx) => {
      if (idx > 0) {
        doc.line(x, cursor, x, cursor + rowHeight);
      }
      doc.text(wrappedCols[idx], x + 1.8, cursor + 4.4);
      x += col.width;
    });

    cursor += rowHeight;
  });

  return cursor + 3;
}

function buildPacienteDetalhes(detalhe) {
  if (detalhe.animal) {
    const a = detalhe.animal;
    const peso = a.peso ? `${Number(a.peso).toLocaleString("pt-BR", { maximumFractionDigits: 2 })} kg` : null;
    const partes = [
      a.codigoProntuario ? `Prontuário: ${a.codigoProntuario}` : null,
      a.especieNome ? `Espécie: ${a.especieNome}` : null,
      a.racaNome ? `Raça: ${a.racaNome}` : null,
      peso ? `Peso: ${peso}` : null,
      a.sexo ? `Sexo: ${a.sexo}` : null,
      a.dataNascimento ? `Nascimento: ${formatDateBr(a.dataNascimento)}` : null,
      a.castrado !== null && a.castrado !== undefined
        ? `Castrado: ${a.castrado ? "Sim" : "Não"}`
        : null,
      a.tipo ? `Tipo: ${a.tipo}` : null,
    ].filter(Boolean);
    return {
      resumo: `${a.nome} (Cadastrado no HVU)`,
      complemento: partes.join("  |  "),
      alergias: a.alergias || null,
      observacoes: null,
    };
  }
  if (detalhe.pacienteAvulsoDados) {
    const p = detalhe.pacienteAvulsoDados;
    const peso = p.peso ? `${Number(p.peso).toLocaleString("pt-BR", { maximumFractionDigits: 2 })} kg` : null;
    const partes = [
      p.codigoProntuario ? `Prontuário: ${p.codigoProntuario}` : null,
      p.especie ? `Espécie: ${p.especie}` : null,
      p.raca ? `Raça: ${p.raca}` : null,
      peso ? `Peso: ${peso}` : null,
      p.sexo ? `Sexo: ${p.sexo}` : null,
      p.dataNascimento ? `Nascimento: ${formatDateBr(p.dataNascimento)}` : null,
      p.tipo ? `Tipo: ${p.tipo}` : null,
    ].filter(Boolean);
    return {
      resumo: `${p.nome || detalhe.pacienteAvulso || "Paciente informado"} (Avulso — sem cadastro no HVU)`,
      complemento: partes.join("  |  "),
      alergias: p.alergias || null,
      observacoes: p.observacoes || null,
    };
  }
  if (detalhe.pacienteAvulso) {
    return {
      resumo: `${detalhe.pacienteAvulso} (Avulso — sem cadastro no HVU)`,
      complemento: "",
      alergias: null,
      observacoes: null,
    };
  }
  return {
    resumo: "Sem paciente vinculado (uso geral do setor)",
    complemento: "",
    alergias: null,
    observacoes: null,
  };
}

export function gerarSolicitacaoPdf(detalhe, { incluirHistorico = false } = {}) {
  const doc = new jsPDF({ orientation: "portrait", unit: "mm", format: "a4" });
  const catLabel =
    CATEGORIA_SOLICITACAO_META[detalhe.categoria]?.label || detalhe.categoria || "Solicitação";
  const statusLabel =
    STATUS_SOLICITACAO_META[detalhe.status]?.label || detalhe.status || "—";
  const sufixoHist = incluirHistorico ? "COM HISTÓRICO" : "SEM HISTÓRICO";
  const titulo = detalhe.contingencia
    ? `SOLICITAÇÃO EM CONTINGÊNCIA (${sufixoHist})`
    : `SOLICITAÇÃO — ${catLabel.toUpperCase()} (${sufixoHist})`;

  addHeader(doc, titulo, detalhe.numeroProtocolo);

  let y = 30;

  // 1. Dados Gerais
  y = drawSectionTitle(doc, y, "1. Identificação e Dados Gerais", titulo, detalhe.numeroProtocolo);
  y = drawTwoColumnPair(
    doc,
    y,
    "Protocolo",
    detalhe.numeroProtocolo,
    "Categoria",
    `${catLabel}${detalhe.contingencia ? " (Contingência)" : ""}`,
    titulo,
    detalhe.numeroProtocolo
  );
  y = drawTwoColumnPair(
    doc,
    y,
    "Status atual",
    statusLabel,
    "Registrada em",
    formatDateTimeBr(detalhe.dataCriacao),
    titulo,
    detalhe.numeroProtocolo
  );
  y = drawTwoColumnPair(
    doc,
    y,
    "Solicitante",
    `${detalhe.medicoNome || "—"}${detalhe.medicoCrmv ? ` (${detalhe.medicoCrmv})` : ""}`,
    "Setor",
    detalhe.setor || "Não informado",
    titulo,
    detalhe.numeroProtocolo
  );
  y = drawTwoColumnPair(
    doc,
    y,
    "Farmacêutico",
    detalhe.farmaceuticoNome
      ? `${detalhe.farmaceuticoNome}${detalhe.farmaceuticoCrf ? ` (${detalhe.farmaceuticoCrf})` : ""}`
      : "Aguardando atendimento",
    detalhe.contingencia && detalhe.dataHoraOcorrencia
      ? "Data/Hora da Ocorrência"
      : "Entrega registrada",
    detalhe.contingencia && detalhe.dataHoraOcorrencia
      ? formatDateTimeBr(detalhe.dataHoraOcorrencia)
      : detalhe.entregueEm
        ? formatDateTimeBr(detalhe.entregueEm)
        : "—",
    titulo,
    detalhe.numeroProtocolo
  );

  if (detalhe.dataProcedimento || detalhe.dataLimiteDevolucaoKit) {
    y = drawTwoColumnPair(
      doc,
      y,
      "Procedimento",
      detalhe.dataProcedimento ? formatDateTimeBr(detalhe.dataProcedimento) : "—",
      "Limite de devolução",
      detalhe.dataLimiteDevolucaoKit ? formatDateTimeBr(detalhe.dataLimiteDevolucaoKit) : "—",
      titulo,
      detalhe.numeroProtocolo
    );
  }
  if (detalhe.dataLimiteRetirada || detalhe.confirmadoRecebimentoEm) {
    y = drawTwoColumnPair(
      doc,
      y,
      "Limite de retirada",
      detalhe.dataLimiteRetirada ? formatDateTimeBr(detalhe.dataLimiteRetirada) : "—",
      "Recebimento confirmado",
      detalhe.confirmadoRecebimentoEm ? formatDateTimeBr(detalhe.confirmadoRecebimentoEm) : "—",
      titulo,
      detalhe.numeroProtocolo
    );
  }

  // Paciente
  const pac = buildPacienteDetalhes(detalhe);
  y = drawFullLine(doc, y + 1, `Paciente: ${pac.resumo}`, titulo, detalhe.numeroProtocolo, 0, true);
  if (pac.complemento) {
    y = drawFullLine(doc, y, pac.complemento, titulo, detalhe.numeroProtocolo, 2);
  }
  if (pac.alergias) {
    y = drawFullLine(doc, y, `Alergias: ${pac.alergias}`, titulo, detalhe.numeroProtocolo, 2, true);
  }
  if (pac.observacoes) {
    y = drawFullLine(doc, y, `Obs. do paciente: ${pac.observacoes}`, titulo, detalhe.numeroProtocolo, 2);
  }

  // 2. Justificativas e Observações
  const notas = [];
  if (detalhe.contingencia) {
    const situacaoCont = detalhe.contingenciaRegularizada
      ? `Comprovada pela farmácia em ${formatDateTimeBr(detalhe.contingenciaRegularizadaEm)}${
          detalhe.observacaoRegularizacao ? ` (${detalhe.observacaoRegularizacao})` : ""
        }`
      : "Aguardando comprovação da farmácia";
    notas.push(
      `Contingência (${detalhe.motivoContingencia || "—"}): ${detalhe.justificativaContingencia || "—"}`
    );
    notas.push(`Situação da contingência: ${situacaoCont}`);
  }
  if (detalhe.justificativaUrgenciaKit) {
    notas.push(`Urgência de kit: ${detalhe.justificativaUrgenciaKit}`);
  }
  if (detalhe.justificativaForaExpediente) {
    notas.push(`Fora do expediente: ${detalhe.justificativaForaExpediente}`);
  }
  if (detalhe.justificativaReservaPessoal) {
    notas.push(`Justificativa técnica de volume: ${detalhe.justificativaReservaPessoal}`);
  }
  if (detalhe.observacoesMedico) {
    notas.push(`Observações do solicitante: ${detalhe.observacoesMedico}`);
  }
  if (detalhe.observacoesFarmaceutico) {
    notas.push(`Observações da farmácia: ${detalhe.observacoesFarmaceutico}`);
  }
  if (detalhe.motivoCancelamento) {
    notas.push(`Motivo do cancelamento: ${detalhe.motivoCancelamento}`);
  }

  if (notas.length > 0) {
    y = drawSectionTitle(doc, y, "2. Justificativas e Observações", titulo, detalhe.numeroProtocolo);
    notas.forEach((n) => {
      y = drawFullLine(doc, y, n, titulo, detalhe.numeroProtocolo);
    });
  }

  // 3. Itens e Dispensação
  y = drawSectionTitle(
    doc,
    y,
    "Itens Solicitados e Lotes Dispensados",
    titulo,
    detalhe.numeroProtocolo
  );
  const itens = detalhe.itens || [];
  if (itens.length === 0) {
    y = drawFullLine(doc, y, "Nenhum item registrado.", titulo, detalhe.numeroProtocolo);
  } else {
    const colsItens = [
      { label: "Produto / Código", width: 66 },
      { label: "Solic.", width: 18 },
      { label: "Disp.", width: 18 },
      { label: "Lotes / Validade / Receituário", width: 80 },
    ];
    const rowsItens = itens.map((item) => {
      const tags = [];
      if (item.controleEspecial) tags.push("Controlado");
      if (item.exigeReceituario) tags.push("Receituário");
      const prodCol = `${item.produtoCodigo} — ${item.produtoNome}${
        tags.length ? ` [${tags.join(", ")}]` : ""
      }${item.observacao ? `\nObs.: ${item.observacao}` : ""}`;

      const disps = (item.dispensacoes || []).filter((d) => !d.estornada);
      const lotesCol =
        disps.length > 0
          ? disps
              .map(
                (d) =>
                  `Lote ${d.numeroLote} (Val. ${formatDateBr(d.dataValidade)}${
                    d.conteudoPorUnidadeLote
                      ? ` · emb. ${formatQtdSolicitacao(d.conteudoPorUnidadeLote)} ${d.unidadeConteudoLote || "mL"}`
                      : ""
                  }) — Qtd: ${formatQtdSolicitacao(d.quantidadeDispensada)} ${item.unidadeMedida || ""}${
                    d.numeroReceituario ? ` · Rec.: ${d.numeroReceituario}` : ""
                  }`
              )
              .join("\n")
          : "Sem baixa de lote registrada";

      return [
        prodCol,
        `${formatQtdSolicitacao(item.quantidadeSolicitada)} ${item.unidadeMedida || ""}`.trim(),
        `${formatQtdSolicitacao(item.quantidadeDispensada ?? 0)} ${item.unidadeMedida || ""}`.trim(),
        lotesCol,
      ];
    });
    y = drawWrappedTable(doc, y, colsItens, rowsItens, titulo, detalhe.numeroProtocolo);
  }

  // Conferência de devolução (quando existir)
  const conferencias = detalhe.conferenciasDevolucao || [];
  if (conferencias.length > 0) {
    y = drawSectionTitle(doc, y, "Conferência de Devolução", titulo, detalhe.numeroProtocolo);
    const colsConf = [
      { label: "Produto / Lote", width: 64 },
      { label: "Destinação", width: 48 },
      { label: "Qtd.", width: 16 },
      { label: "Detalhes / Prazo", width: 54 },
    ];
    const rowsConf = conferencias.map((conf) => {
      const destLabel = DESTINACAO_ITEM_META[conf.destinacao]?.label || conf.destinacao;
      const detalhes = [
        conf.numeroReceituario ? `Rec.: ${conf.numeroReceituario}` : null,
        conf.justificativa ? `Just.: ${conf.justificativa}` : null,
        conf.reintegradoAoEstoque ? "Reintegrado ao estoque" : null,
        conf.regularizadoNoPrazo ? "No prazo" : "Fora do prazo",
      ]
        .filter(Boolean)
        .join(" · ");
      return [
        `${conf.produtoCodigo} — ${conf.produtoNome}\nLote ${conf.numeroLote} (Val. ${formatDateBr(conf.dataValidade)})`,
        destLabel,
        `${formatQtdSolicitacao(conf.quantidade)} ${conf.unidadeMedida || ""}`.trim(),
        detalhes,
      ];
    });
    y = drawWrappedTable(doc, y, colsConf, rowsConf, titulo, detalhe.numeroProtocolo);
  }

  // Histórico (somente quando incluirHistorico = true)
  const historico = detalhe.historico || [];
  if (incluirHistorico && historico.length > 0) {
    y = drawSectionTitle(
      doc,
      y,
      "Histórico de Movimentações da Solicitação",
      titulo,
      detalhe.numeroProtocolo
    );
    const colsHist = [
      { label: "Data / Hora", width: 32 },
      { label: "Status", width: 38 },
      { label: "Responsável", width: 38 },
      { label: "Descrição do Evento", width: 74 },
    ];
    const rowsHist = historico.map((h) => [
      formatDateTimeBr(h.dataHora),
      STATUS_SOLICITACAO_META[h.statusNovo]?.label || h.statusNovo || "—",
      h.usuarioNome || "—",
      h.descricao || "—",
    ]);
    y = drawWrappedTable(doc, y, colsHist, rowsHist, titulo, detalhe.numeroProtocolo);
  }

  // Assinaturas (com quebra de linha para nunca colidir nomes longos)
  const leftSigText = `${detalhe.medicoNome || "Solicitante"}${
    detalhe.medicoCrmv ? ` (${detalhe.medicoCrmv})` : ""
  }`;
  const rightSigText = `${detalhe.farmaceuticoNome || "Farmacêutico SFAR"}${
    detalhe.farmaceuticoCrf ? ` (${detalhe.farmaceuticoCrf})` : ""
  }`;
  doc.setFont("helvetica", "normal");
  doc.setFontSize(8.5);
  const leftSigLines = doc.splitTextToSize(leftSigText, 80);
  const rightSigLines = doc.splitTextToSize(rightSigText, 80);
  const sigHeight = Math.max(leftSigLines.length, rightSigLines.length) * 4.5 + 16;

  y = ensureSpace(doc, y + 6, sigHeight, titulo, detalhe.numeroProtocolo);
  y += 10;
  doc.setDrawColor(107, 114, 128);
  doc.line(MARGIN_X, y, MARGIN_X + 82, y);
  doc.line(MARGIN_X + 100, y, PAGE_WIDTH - MARGIN_X, y);
  y += 4.5;
  doc.setTextColor(31, 41, 55);
  doc.text(leftSigLines, MARGIN_X, y);
  doc.text(rightSigLines, MARGIN_X + 100, y);

  addPageNumbers(doc, formatAgoraBr());

  const sufixoArquivo = incluirHistorico ? "com-historico" : "sem-historico";
  doc.save(`solicitacao-${detalhe.numeroProtocolo}-${sufixoArquivo}.pdf`);
}

export function gerarSolicitacaoCompletaPdf(detalhe) {
  return gerarSolicitacaoPdf(detalhe, { incluirHistorico: true });
}
