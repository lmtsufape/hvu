import { jsPDF } from "jspdf";
import {
  CATEGORIA_SOLICITACAO_META,
  DESTINACAO_ITEM_META,
  STATUS_SOLICITACAO_META,
  formatDateBr,
  formatDateTimeBr,
} from "./solicitacaoUtils";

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
  doc.rect(0, 0, doc.internal.pageSize.getWidth(), 22, "F");
  doc.setTextColor(255, 255, 255);
  doc.setFontSize(13);
  doc.text("HVU / UFAPE — Farmácia Hospitalar (SFAR)", 14, 10);
  doc.setFontSize(10);
  doc.text(`${titulo} · Protocolo ${protocolo}`, 14, 17);
  doc.setTextColor(31, 41, 55);
}

function ensureSpace(doc, y, needed, titulo, protocolo) {
  if (y + needed > 276) {
    doc.addPage();
    addHeader(doc, titulo, protocolo);
    return 30;
  }
  return y;
}

export function gerarSolicitacaoCompletaPdf(detalhe) {
  const doc = new jsPDF({ orientation: "portrait", unit: "mm", format: "a4" });
  const catLabel =
    CATEGORIA_SOLICITACAO_META[detalhe.categoria]?.label || detalhe.categoria || "Solicitação";
  const statusLabel =
    STATUS_SOLICITACAO_META[detalhe.status]?.label || detalhe.status || "—";
  const titulo = detalhe.contingencia
    ? `SOLICITAÇÃO ${catLabel.toUpperCase()} (CONTINGÊNCIA)`
    : `SOLICITAÇÃO — ${catLabel.toUpperCase()}`;

  addHeader(doc, titulo, detalhe.numeroProtocolo);

  let y = 30;
  const writeSection = (label) => {
    y = ensureSpace(doc, y, 12, titulo, detalhe.numeroProtocolo);
    doc.setFillColor(238, 248, 243);
    doc.rect(14, y - 4.5, 182, 7, "F");
    doc.setFontSize(10.5);
    doc.setTextColor(40, 91, 67);
    doc.text(label, 16, y);
    doc.setTextColor(31, 41, 55);
    doc.setFontSize(9.5);
    y += 7;
  };

  const writeLine = (texto, indent = 14) => {
    const linhas = doc.splitTextToSize(String(texto), 196 - indent);
    y = ensureSpace(doc, y, linhas.length * 4.8 + 1.5, titulo, detalhe.numeroProtocolo);
    doc.text(linhas, indent, y);
    y += linhas.length * 4.8 + 1;
  };

  // 1. Dados gerais
  writeSection("1. Identificação e Dados Gerais");
  writeLine(`Protocolo: ${detalhe.numeroProtocolo}    |    Categoria: ${catLabel}${detalhe.contingencia ? " (Contingência)" : ""}`);
  writeLine(`Status atual: ${statusLabel}    |    Aberta em: ${formatDateTimeBr(detalhe.dataCriacao)}`);
  writeLine(
    `Solicitante: ${detalhe.medicoNome || "—"} (${detalhe.medicoCrmv || "—"})${
      detalhe.setor ? `    |    Setor: ${detalhe.setor}` : ""
    }`
  );
  if (detalhe.farmaceuticoNome) {
    writeLine(
      `Farmacêutico responsável: ${detalhe.farmaceuticoNome}${
        detalhe.farmaceuticoCrf ? ` (${detalhe.farmaceuticoCrf})` : ""
      }`
    );
  }
  const pacienteTexto = detalhe.animal
    ? `${detalhe.animal.nome}${
        detalhe.animal.codigoProntuario ? ` (Prontuário ${detalhe.animal.codigoProntuario})` : ""
      }${detalhe.animal.especieNome ? ` — ${detalhe.animal.especieNome}` : ""}${
        detalhe.animal.racaNome ? ` / ${detalhe.animal.racaNome}` : ""
      }`
    : detalhe.pacienteAvulso
    ? `${detalhe.pacienteAvulso} (Paciente avulso / sem cadastro no HVU)`
    : "Sem paciente vinculado";
  writeLine(`Paciente: ${pacienteTexto}`);

  // Datas e prazos relevantes
  const prazos = [];
  if (detalhe.dataProcedimento) {
    prazos.push(`Procedimento: ${formatDateTimeBr(detalhe.dataProcedimento)}`);
  }
  if (detalhe.prazoMontagem) {
    prazos.push(`Prazo de montagem: ${formatDateTimeBr(detalhe.prazoMontagem)}`);
  }
  if (detalhe.dataLimiteRetirada) {
    prazos.push(`Limite de retirada: ${formatDateTimeBr(detalhe.dataLimiteRetirada)}`);
  }
  if (detalhe.dataLimiteDevolucaoKit) {
    prazos.push(`Limite de devolução: ${formatDateTimeBr(detalhe.dataLimiteDevolucaoKit)}`);
  }
  if (detalhe.prazoRegularizacaoContingencia) {
    prazos.push(
      `Prazo regularização contingência: ${formatDateTimeBr(detalhe.prazoRegularizacaoContingencia)}${
        detalhe.contingenciaRegularizadaEm
          ? ` (Regularizada em ${formatDateTimeBr(detalhe.contingenciaRegularizadaEm)})`
          : ""
      }`
    );
  }
  if (detalhe.entregueEm) {
    prazos.push(`Entrega registrada: ${formatDateTimeBr(detalhe.entregueEm)}`);
  }
  if (detalhe.confirmadoRecebimentoEm) {
    prazos.push(`Recebimento confirmado: ${formatDateTimeBr(detalhe.confirmadoRecebimentoEm)}`);
  }
  prazos.forEach((p) => writeLine(p));

  // Justificativas e observações
  const notas = [];
  if (detalhe.contingencia && (detalhe.motivoContingencia || detalhe.justificativaContingencia)) {
    notas.push(
      `Contingência: ${detalhe.motivoContingencia || "—"}${
        detalhe.justificativaContingencia ? ` — ${detalhe.justificativaContingencia}` : ""
      }`
    );
  }
  if (detalhe.justificativaUrgenciaKit) {
    notas.push(`Urgência de kit: ${detalhe.justificativaUrgenciaKit}`);
  }
  if (detalhe.justificativaForaExpediente) {
    notas.push(`Fora do expediente: ${detalhe.justificativaForaExpediente}`);
  }
  if (detalhe.justificativaReservaPessoal) {
    notas.push(`Justificativa de consumo acima da média: ${detalhe.justificativaReservaPessoal}`);
  }
  if (detalhe.observacoesMedico) {
    notas.push(`Observações do solicitante: ${detalhe.observacoesMedico}`);
  }
  if (detalhe.observacoesFarmaceutico) {
    notas.push(`Observações da farmácia: ${detalhe.observacoesFarmaceutico}`);
  }
  if (notas.length > 0) {
    y += 2;
    writeSection("2. Justificativas e Observações");
    notas.forEach((n) => writeLine(n));
  }

  // Itens da solicitação
  y += 2;
  writeSection("Itens Solicitados e Dispensação");
  const itens = detalhe.itens || [];
  if (itens.length === 0) {
    writeLine("Nenhum item registrado.");
  } else {
    itens.forEach((item, idx) => {
      const tags = [];
      if (item.controleEspecial) tags.push("Controlado");
      if (item.exigeReceituario) tags.push("Exige receituário");
      const tagStr = tags.length > 0 ? ` [${tags.join(" · ")}]` : "";
      writeLine(
        `${idx + 1}. ${item.produtoCodigo} — ${item.produtoNome}${tagStr}`
      );
      writeLine(
        `Solicitado: ${item.quantidadeSolicitada} ${item.unidadeMedida || ""}  |  Dispensado: ${
          item.quantidadeDispensada ?? 0
        }  |  Devolvido: ${item.quantidadeDevolvida ?? 0}  |  Descartado: ${
          item.quantidadeDescartada ?? 0
        }`,
        18
      );
      if (item.observacao) {
        writeLine(`Obs. do item: ${item.observacao}`, 18);
      }
      const disps = (item.dispensacoes || []).filter((d) => !d.estornada);
      disps.forEach((d) => {
        writeLine(
          `Dispensação: Lote ${d.numeroLote} | Val. ${formatDateBr(d.dataValidade)} | Qtd ${
            d.quantidadeDispensada
          }${d.numeroReceituario ? ` | Receituário: ${d.numeroReceituario}` : ""} | Em ${formatDateTimeBr(
            d.dataDispensacao
          )}`,
          20
        );
      });
      const reservas = (item.reservas || []).filter((r) => r.ativa);
      reservas.forEach((r) => {
        writeLine(
          `Reserva ativa: Lote ${r.numeroLote} | Val. ${formatDateBr(r.dataValidade)} | Qtd ${
            r.quantidadeReservada
          }`,
          20
        );
      });
      y += 1.5;
    });
  }

  // Conferência de devolução (quando existir)
  const conferencias = detalhe.conferenciasDevolucao || [];
  if (conferencias.length > 0) {
    y += 2;
    writeSection("Conferência de Devolução");
    conferencias.forEach((conf) => {
      const destLabel = DESTINACAO_ITEM_META[conf.destinacao]?.label || conf.destinacao;
      writeLine(
        `• ${conf.produtoCodigo} — ${conf.produtoNome} | Lote ${conf.numeroLote} | Qtd: ${
          conf.quantidade
        } | Destinação: ${destLabel}${
          conf.numeroReceituario ? ` | Receituário: ${conf.numeroReceituario}` : ""
        }${conf.justificativa ? ` | Justificativa: ${conf.justificativa}` : ""}`
      );
    });
  }

  // Histórico / Linha do tempo
  const historico = detalhe.historico || [];
  if (historico.length > 0) {
    y += 2;
    writeSection("Histórico de Movimentações da Solicitação");
    historico.forEach((h) => {
      const novoLabel = STATUS_SOLICITACAO_META[h.statusNovo]?.label || h.statusNovo;
      writeLine(
        `• ${formatDateTimeBr(h.dataHora)} — ${novoLabel}${
          h.usuarioNome ? ` (${h.usuarioNome})` : ""
        }${h.descricao ? `: ${h.descricao}` : ""}`
      );
    });
  }

  // Assinaturas e rodapé de emissão
  y = ensureSpace(doc, y + 8, 28, titulo, detalhe.numeroProtocolo);
  y += 8;
  doc.line(14, y, 92, y);
  doc.line(112, y, 194, y);
  y += 5;
  doc.setFontSize(9);
  doc.text(`${detalhe.medicoNome || "Solicitante"} (${detalhe.medicoCrmv || "Registro"})`, 14, y);
  doc.text(
    `${detalhe.farmaceuticoNome || "Farmacêutico SFAR"}${
      detalhe.farmaceuticoCrf ? ` (${detalhe.farmaceuticoCrf})` : ""
    }`,
    112,
    y
  );
  y += 8;
  doc.setFontSize(8);
  doc.setTextColor(110, 125, 117);
  doc.text(`Documento emitido eletronicamente pelo GestãoHVU (SFAR) em ${formatAgoraBr()}.`, 14, y);

  doc.save(`solicitacao-${detalhe.numeroProtocolo}.pdf`);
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
