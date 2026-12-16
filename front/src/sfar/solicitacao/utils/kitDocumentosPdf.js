import { jsPDF } from "jspdf";
import {
  DESTINACAO_ITEM_META,
  STATUS_SOLICITACAO_META,
  formatDateBr,
  formatDateTimeBr,
} from "./solicitacaoUtils";

function addHeader(doc, titulo, protocolo) {
  doc.setFillColor(50, 112, 83);
  doc.rect(0, 0, doc.internal.pageSize.getWidth(), 22, "F");
  doc.setTextColor(255, 255, 255);
  doc.setFontSize(13);
  doc.text("HVU / UFAPE — Farmácia Hospitalar (SFAR)", 14, 10);
  doc.setFontSize(10);
  doc.text(`${titulo} · Protocolo ${protocolo}`, 14, 17);
  doc.setTextColor(31, 41, 55);
}

export function gerarEtiquetaKitPdf(detalhe) {
  const doc = new jsPDF({ orientation: "landscape", unit: "mm", format: [105, 148] });
  addHeader(doc, "ETIQUETA DE IDENTIFICAÇÃO — KIT CIRÚRGICO", detalhe.numeroProtocolo);

  let y = 30;
  doc.setFontSize(10);
  doc.text(`Médico Solicitante: ${detalhe.medicoNome || "—"} (${detalhe.medicoCrmv || "—"})`, 10, y);
  if (detalhe.setor) {
    doc.text(`Setor: ${detalhe.setor}`, 95, y);
  }
  y += 6;
  doc.text(
    `Paciente: ${
      detalhe.animal
        ? `${detalhe.animal.nome} (Prontuário ${detalhe.animal.codigoProntuario || "—"})`
        : detalhe.pacienteAvulso || "Não vinculado"
    }`,
    10,
    y
  );
  y += 6;
  doc.text(`Procedimento: ${formatDateTimeBr(detalhe.dataProcedimento)}`, 10, y);
  y += 6;
  doc.text(`Devolução prevista até: ${formatDateTimeBr(detalhe.dataLimiteDevolucaoKit)}`, 10, y);
  y += 6;
  doc.text(`Farmacêutico: ${detalhe.farmaceuticoNome || "—"} (${detalhe.farmaceuticoCrf || "—"})`, 10, y);

  y += 8;
  doc.setFontSize(9);
  doc.text("Itens dispensados / reservados:", 10, y);
  y += 5;

  (detalhe.itens || []).forEach((item) => {
    const disps = (item.dispensacoes || []).filter((d) => !d.estornada);
    const lotesTexto = disps.length > 0
      ? disps.map((d) => `Lote ${d.numeroLote} (Val. ${formatDateBr(d.dataValidade)}) x${d.quantidadeDispensada}`).join("; ")
      : `Solicitado: ${item.quantidadeSolicitada} ${item.unidadeMedida}`;
    const linha = `• ${item.produtoNome} — ${lotesTexto}`;
    const quebradas = doc.splitTextToSize(linha, 128);
    if (y + quebradas.length * 4.5 > 98) {
      doc.addPage();
      y = 14;
    }
    doc.text(quebradas, 10, y);
    y += quebradas.length * 4.5;
  });

  doc.save(`etiqueta-kit-${detalhe.numeroProtocolo}.pdf`);
}

export function gerarTermoRetiradaPdf(detalhe) {
  const doc = new jsPDF({ orientation: "portrait", unit: "mm", format: "a4" });
  addHeader(doc, "TERMO ELETRÔNICO DE RETIRADA DE MATERIAIS / KIT", detalhe.numeroProtocolo);

  let y = 32;
  doc.setFontSize(10);
  doc.text(`Protocolo: ${detalhe.numeroProtocolo}`, 14, y);
  doc.text(`Status: ${STATUS_SOLICITACAO_META[detalhe.status]?.label || detalhe.status}`, 110, y);
  y += 6;
  doc.text(`Médico Solicitante: ${detalhe.medicoNome || "—"} (${detalhe.medicoCrmv || "—"})`, 14, y);
  if (detalhe.setor) {
    doc.text(`Setor: ${detalhe.setor}`, 110, y);
  }
  y += 6;
  doc.text(`Farmacêutico Responsável: ${detalhe.farmaceuticoNome || "—"} (${detalhe.farmaceuticoCrf || "—"})`, 14, y);
  y += 6;
  doc.text(
    `Paciente: ${
      detalhe.animal
        ? `${detalhe.animal.nome} (Prontuário ${detalhe.animal.codigoProntuario || "—"})`
        : detalhe.pacienteAvulso || "Não vinculado"
    }`,
    14,
    y
  );
  y += 6;
  if (detalhe.dataProcedimento) {
    doc.text(`Data/Hora do Procedimento: ${formatDateTimeBr(detalhe.dataProcedimento)}`, 14, y);
    y += 6;
  }
  doc.text(`Entrega registrada em: ${formatDateTimeBr(detalhe.entregueEm)}`, 14, y);
  doc.text(`Recebimento confirmado em: ${formatDateTimeBr(detalhe.confirmadoRecebimentoEm)}`, 110, y);
  y += 10;

  doc.setFontSize(11);
  doc.text("Materiais Dispensados", 14, y);
  y += 6;
  doc.setFontSize(9);

  (detalhe.itens || []).forEach((item) => {
    const disps = (item.dispensacoes || []).filter((d) => !d.estornada);
    const resumo = disps.length > 0
      ? disps.map((d) => `Lote ${d.numeroLote} | Val. ${formatDateBr(d.dataValidade)} | Qtd ${d.quantidadeDispensada}${d.numeroReceituario ? ` | Rec. ${d.numeroReceituario}` : ""}`).join(" ; ")
      : `Solicitado ${item.quantidadeSolicitada} | Dispensado ${item.quantidadeDispensada}`;
    const linhas = doc.splitTextToSize(`${item.produtoCodigo} — ${item.produtoNome}: ${resumo}`, 182);
    if (y + linhas.length * 5 > 270) {
      doc.addPage();
      y = 20;
    }
    doc.text(linhas, 14, y);
    y += linhas.length * 5 + 1.5;
  });

  y += 8;
  const termo = doc.splitTextToSize(
    "Declaro ter recebido os materiais e/ou kit cirúrgico descritos acima em conformidade para uso clínico-hospitalar, comprometendo-me com a devida conferência e devolução das sobras, embalagens e receituários de itens controlados dentro do prazo operacional estabelecido pela SFAR.",
    182
  );
  doc.text(termo, 14, y);
  y += termo.length * 5 + 14;

  doc.line(14, y, 92, y);
  doc.line(112, y, 194, y);
  y += 5;
  doc.text(`${detalhe.medicoNome || "Médico Solicitante"} (${detalhe.medicoCrmv || "CRMV"})`, 14, y);
  doc.text(`${detalhe.farmaceuticoNome || "Farmacêutico SFAR"} (${detalhe.farmaceuticoCrf || "CRF"})`, 112, y);

  doc.save(`termo-retirada-${detalhe.numeroProtocolo}.pdf`);
}

export function gerarTermoDevolucaoConferenciaPdf(detalhe) {
  const doc = new jsPDF({ orientation: "portrait", unit: "mm", format: "a4" });
  addHeader(doc, "TERMO ELETRÔNICO DE DEVOLUÇÃO E CONFERÊNCIA", detalhe.numeroProtocolo);

  let y = 32;
  doc.setFontSize(10);
  doc.text(`Protocolo: ${detalhe.numeroProtocolo}`, 14, y);
  doc.text(`Devolução informada em: ${formatDateTimeBr(detalhe.dataDevolucaoMedico)}`, 105, y);
  y += 6;
  doc.text(`Médico Solicitante: ${detalhe.medicoNome || "—"} (${detalhe.medicoCrmv || "—"})`, 14, y);
  if (detalhe.setor) {
    doc.text(`Setor: ${detalhe.setor}`, 110, y);
  }
  y += 6;
  doc.text(`Farmacêutico Conferente: ${detalhe.farmaceuticoNome || "—"} (${detalhe.farmaceuticoCrf || "—"})`, 14, y);
  y += 6;
  if (detalhe.motivoDevolucao) {
    doc.text(`Motivo da devolução: ${detalhe.motivoDevolucao}`, 14, y);
    y += 6;
  }

  y += 4;
  doc.setFontSize(11);
  doc.text("Resultado da Conferência por Item e Lote", 14, y);
  y += 6;
  doc.setFontSize(9);

  const conferencias = detalhe.conferenciasDevolucao || [];
  if (conferencias.length === 0) {
    doc.text("Nenhuma conferência registrada até o momento.", 14, y);
    y += 8;
  } else {
    conferencias.forEach((conf) => {
      const destLabel = DESTINACAO_ITEM_META[conf.destinacao]?.label || conf.destinacao;
      const linha = `${conf.produtoCodigo} — ${conf.produtoNome} | Lote ${conf.numeroLote} (Val. ${formatDateBr(conf.dataValidade)}) | Qtd: ${conf.quantidade} | Destinação: ${destLabel}${conf.numeroReceituario ? ` | Receituário: ${conf.numeroReceituario}` : ""}${conf.justificativa ? ` | Justificativa: ${conf.justificativa}` : ""} | ${conf.regularizadoNoPrazo ? "No prazo" : "Fora do prazo"}`;
      const quebradas = doc.splitTextToSize(linha, 182);
      if (y + quebradas.length * 5 > 270) {
        doc.addPage();
        y = 20;
      }
      doc.text(quebradas, 14, y);
      y += quebradas.length * 5 + 2;
    });
  }

  y += 14;
  doc.line(14, y, 92, y);
  doc.line(112, y, 194, y);
  y += 5;
  doc.text(`${detalhe.medicoNome || "Médico Solicitante"} (${detalhe.medicoCrmv || "CRMV"})`, 14, y);
  doc.text(`${detalhe.farmaceuticoNome || "Farmacêutico Conferente"} (${detalhe.farmaceuticoCrf || "CRF"})`, 112, y);

  doc.save(`termo-devolucao-${detalhe.numeroProtocolo}.pdf`);
}
