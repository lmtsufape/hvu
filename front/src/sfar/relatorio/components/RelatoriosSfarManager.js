import React, { useCallback, useEffect, useState } from "react";
import { toast } from "react-toastify";
import { jsPDF } from "jspdf";
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
} from "recharts";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  KpiCard,
  StatusBadge,
  FilterBar,
  DataTable,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  listarMedicosSfar,
  listarSetoresSfar,
} from "../../solicitacao/services/solicitacaoService";
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
import { listarLotesEstoque } from "../../estoque/services/estoqueService";
import {
  SITUACAO_LOTE_META,
  formatQtd,
  formatSaldoLoteResumo,
} from "../../estoque/utils/estoqueUtils";
import {
  buscarRelatorioSolicitacoes,
  buscarRelatorioMovimentacoes,
  buscarRelatorioDevolucoes,
  buscarLivroControlados,
} from "../services/relatorioService";
import {
  getPeriodoPadraoRelatorio,
  validatePeriodoRelatorio,
  downloadCsvFile,
} from "../utils/relatorioUtils";
import {
  mergeSetoresSugestoes,
  STATUS_SOLICITACAO_META,
  CATEGORIA_SOLICITACAO_META,
  DESTINACAO_ITEM_META,
  formatDateBr,
  formatDateTimeBr,
  extractApiErrorMessage,
} from "../../solicitacao/utils/solicitacaoUtils";

const ABAS = [
  { key: "solicitacoes", label: "Solicitações & Contingência", icon: "clipboardList" },
  { key: "movimentacoes", label: "Movimentações de Estoque", icon: "boxes" },
  { key: "devolucoes", label: "Devoluções & Conferência", icon: "rotateLeft" },
  { key: "controlados", label: "Livro de Controlados", icon: "shield" },
  { key: "inventario", label: "Inventário / Estoque Atual", icon: "clipboardCheck" },
];

const TIPOS_MOVIMENTACAO = [
  "ENTRADA_NOTA",
  "ENTRADA_AVULSA",
  "ENTRADA_DEVOLUCAO",
  "SAIDA_DISPENSACAO",
  "SAIDA_DESCARTE",
  "SAIDA_DOACAO",
  "SAIDA_PERMUTA",
  "RESERVA_KIT",
  "LIBERACAO_RESERVA",
  "AJUSTE_INVENTARIO",
];

function RelatoriosSfarManager() {
  const periodoInicial = getPeriodoPadraoRelatorio(30);
  const [aba, setAba] = useState("solicitacoes");
  const [dataInicio, setDataInicio] = useState(periodoInicial.dataInicio);
  const [dataFim, setDataFim] = useState(periodoInicial.dataFim);
  const [categoria, setCategoria] = useState("");
  const [status, setStatus] = useState("");
  const [setor, setSetor] = useState("");
  const [medicoId, setMedicoId] = useState("");
  const [produtoId, setProdutoId] = useState("");
  const [tipoMovimentacao, setTipoMovimentacao] = useState("");
  const [destinacao, setDestinacao] = useState("");
  const [somenteContingencia, setSomenteContingencia] = useState(false);

  const [medicos, setMedicos] = useState([]);
  const [produtos, setProdutos] = useState([]);
  const [setoresSugestoes, setSetoresSugestoes] = useState(() => mergeSetoresSugestoes([]));
  const [situacaoInventario, setSituacaoInventario] = useState("");
  const [somenteComSaldo, setSomenteComSaldo] = useState(true);
  const [loading, setLoading] = useState(true);

  const [relSolicitacoes, setRelSolicitacoes] = useState(null);
  const [relMovimentacoes, setRelMovimentacoes] = useState([]);
  const [relDevolucoes, setRelDevolucoes] = useState([]);
  const [relControlados, setRelControlados] = useState(null);
  const [relInventario, setRelInventario] = useState([]);

  useEffect(() => {
    Promise.all([
      listarMedicosSfar().catch(() => []),
      listarOpcoesProdutos().catch(() => []),
      listarSetoresSfar().catch(() => []),
    ]).then(([meds, prods, setores]) => {
      setMedicos(Array.isArray(meds) ? meds : []);
      setProdutos(Array.isArray(prods) ? prods : []);
      setSetoresSugestoes(mergeSetoresSugestoes(setores));
    });
  }, []);

  const carregar = useCallback(async () => {
    const erroPeriodo = validatePeriodoRelatorio(dataInicio, dataFim);
    if (erroPeriodo) {
      toast.warning(erroPeriodo);
      return;
    }
    setLoading(true);
    try {
      const [solData, movData, devData, ctrlData, invData] = await Promise.all([
        buscarRelatorioSolicitacoes({
          dataInicio,
          dataFim,
          categoria: categoria || undefined,
          status: status || undefined,
          medicoId: medicoId || undefined,
          setor: setor || undefined,
          somenteContingencia,
        }),
        buscarRelatorioMovimentacoes({
          dataInicio,
          dataFim,
          tipoMovimentacao: tipoMovimentacao || undefined,
          produtoId: produtoId || undefined,
        }),
        buscarRelatorioDevolucoes({
          dataInicio,
          dataFim,
          destinacao: destinacao || undefined,
          medicoId: medicoId || undefined,
          setor: setor || undefined,
        }),
        buscarLivroControlados({
          dataInicio,
          dataFim,
          produtoId: produtoId || undefined,
          medicoId: medicoId || undefined,
        }),
        listarLotesEstoque({
          situacao: situacaoInventario || undefined,
        }).catch(() => []),
      ]);
      setRelSolicitacoes(solData);
      setRelMovimentacoes(Array.isArray(movData) ? movData : []);
      setRelDevolucoes(Array.isArray(devData) ? devData : []);
      setRelControlados(ctrlData);
      const lotesInv = Array.isArray(invData) ? invData : [];
      setRelInventario(
        somenteComSaldo
          ? lotesInv.filter(
              (l) => Number(l.saldoTotalConteudo ?? l.quantidadeAtual ?? 0) > 0
            )
          : lotesInv
      );
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os relatórios."));
    } finally {
      setLoading(false);
    }
  }, [
    dataInicio,
    dataFim,
    categoria,
    status,
    setor,
    medicoId,
    produtoId,
    tipoMovimentacao,
    destinacao,
    somenteContingencia,
    situacaoInventario,
    somenteComSaldo,
  ]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const handleLimparFiltros = () => {
    const padrao = getPeriodoPadraoRelatorio(30);
    setDataInicio(padrao.dataInicio);
    setDataFim(padrao.dataFim);
    setCategoria("");
    setStatus("");
    setSetor("");
    setMedicoId("");
    setProdutoId("");
    setTipoMovimentacao("");
    setDestinacao("");
    setSomenteContingencia(false);
    setSituacaoInventario("");
    setSomenteComSaldo(true);
  };

  const handleExportarExcel = () => {
    if (aba === "solicitacoes") {
      const rows = (relSolicitacoes?.solicitacoes || []).map((r) => [
        r.numeroProtocolo,
        formatDateTimeBr(r.dataCriacao),
        CATEGORIA_SOLICITACAO_META[r.categoria]?.label || r.categoria,
        STATUS_SOLICITACAO_META[r.status]?.label || r.status,
        r.contingencia ? "Sim" : "Não",
        r.medicoNome,
        r.medicoCrmv || "",
        r.setor || "",
        r.animalNome || "",
        r.quantidadeItens,
      ]);
      downloadCsvFile(
        `sfar-relatorio-solicitacoes-${dataInicio}-a-${dataFim}.csv`,
        ["Protocolo", "Data", "Categoria", "Status", "Contingência", "Médico", "CRMV", "Setor", "Paciente", "Itens"],
        rows
      );
    } else if (aba === "movimentacoes") {
      const rows = relMovimentacoes.map((m) => [
        formatDateTimeBr(m.dataHora),
        m.tipoMovimentacao,
        m.produtoCodigo,
        m.produtoNome,
        m.numeroLote,
        `${formatQtd(m.quantidade)} ${m.unidadeMedida || ""}`.trim(),
        formatQtd(m.saldoAnterior),
        formatQtd(m.saldoPosterior),
        m.usuarioNome,
        m.motivo,
      ]);
      downloadCsvFile(
        `sfar-movimentacoes-${dataInicio}-a-${dataFim}.csv`,
        ["Data/Hora", "Tipo", "Código", "Produto", "Lote", "Qtd", "Saldo Ant.", "Saldo Post.", "Responsável", "Motivo"],
        rows
      );
    } else if (aba === "devolucoes") {
      const rows = relDevolucoes.map((d) => [
        formatDateTimeBr(d.dataRegistro),
        d.numeroProtocolo,
        d.medicoNome,
        d.setor || "",
        d.produtoNome,
        d.numeroLote,
        DESTINACAO_ITEM_META[d.destinacao]?.label || d.destinacao,
        `${formatQtd(d.quantidade)} ${d.unidadeMedida || ""}`.trim(),
        d.numeroReceituario || "",
        d.regularizadoNoPrazo ? "No prazo" : "Fora do prazo",
        d.farmaceuticoNome,
      ]);
      downloadCsvFile(
        `sfar-devolucoes-${dataInicio}-a-${dataFim}.csv`,
        ["Data", "Protocolo", "Médico", "Setor", "Produto", "Lote", "Destinação", "Qtd", "Receituário", "Prazo", "Farmacêutico"],
        rows
      );
    } else if (aba === "controlados") {
      const rows = (relControlados?.registros || []).map((c) => [
        formatDateTimeBr(c.dataHora),
        c.tipoEvento,
        c.produtoCodigo,
        c.produtoNome,
        c.numeroLote,
        formatDateBr(c.dataValidade),
        `${formatQtd(c.quantidade)} ${c.unidadeMedida || ""}`.trim(),
        c.numeroReceituario || "",
        c.protocolo || "",
        c.medicoNome || "",
        c.medicoCrmv || "",
        c.pacienteNome || "",
        c.responsavelFarmacia || "",
        c.observacao || "",
      ]);
      downloadCsvFile(
        `sfar-livro-controlados-${dataInicio}-a-${dataFim}.csv`,
        [
          "Data/Hora",
          "Evento",
          "Código",
          "Medicamento",
          "Lote",
          "Validade",
          "Qtd",
          "Receituário",
          "Protocolo",
          "Médico",
          "CRMV",
          "Paciente",
          "Farmacêutico",
          "Observação",
        ],
        rows
      );
    } else {
      const rows = relInventario.map((l) => [
        l.produtoCodigo,
        l.produtoNome,
        l.categoria,
        l.unidadeMedida,
        l.numeroLote,
        l.fabricante,
        formatDateBr(l.dataValidade),
        l.localizacaoArmazenamento || "",
        SITUACAO_LOTE_META[l.situacao]?.label || l.situacao,
        formatSaldoLoteResumo(l),
        "",
      ]);
      downloadCsvFile(
        `sfar-inventario-estoque-${dataFim}.csv`,
        [
          "Código",
          "Produto",
          "Categoria",
          "Unidade",
          "Lote",
          "Fabricante",
          "Validade",
          "Localização",
          "Situação",
          "Saldo Sistema",
          "Qtd. Física (Conferência)",
        ],
        rows
      );
    }
    toast.success("Planilha CSV/Excel exportada com sucesso.");
  };

  const handleExportarPdf = (abaAlvo = aba) => {
    const doc = new jsPDF({ orientation: "landscape", unit: "mm", format: "a4" });
    const pageWidth = 297;
    const marginX = 12;
    const contentWidth = pageWidth - marginX * 2; // 273 mm
    const pageBottom = 194;

    const agora = new Date();
    const emitidoEm = `${String(agora.getDate()).padStart(2, "0")}/${String(
      agora.getMonth() + 1
    ).padStart(2, "0")}/${agora.getFullYear()} às ${String(agora.getHours()).padStart(
      2,
      "0"
    )}:${String(agora.getMinutes()).padStart(2, "0")}`;

    const tituloAba = ABAS.find((a) => a.key === abaAlvo)?.label || "Relatório SFAR";

    const addHeader = () => {
      doc.setFillColor(50, 112, 83);
      doc.rect(0, 0, pageWidth, 19, "F");
      doc.setTextColor(255, 255, 255);
      doc.setFont("helvetica", "bold");
      doc.setFontSize(12);
      doc.text(`HVU / UFAPE — Farmácia Hospitalar (SFAR) · ${tituloAba}`, marginX, 11.5);
      doc.setFont("helvetica", "normal");
      doc.setTextColor(31, 41, 55);
    };

    addHeader();
    let y = 26;
    doc.setFontSize(9);

    let columns = [];
    let rows = [];
    let resumoTexto = "";

    if (abaAlvo === "inventario") {
      const totalEmbalagensFechadas = relInventario.reduce(
        (acc, l) => acc + Number(l.quantidadeAtual || 0),
        0
      );
      const lotesComAberto = relInventario.filter((l) => Number(l.conteudoAbertoAtual || 0) > 0).length;
      resumoTexto = `Posição Atual do Estoque (Inventário Físico) · Emitido em ${emitidoEm} · Lotes listados: ${relInventario.length} · Embalagens fechadas: ${totalEmbalagensFechadas}${lotesComAberto > 0 ? ` · Lotes com frasco aberto: ${lotesComAberto}` : ""}`;
      columns = [
        { label: "Código", width: 20 },
        { label: "Produto / Categoria", width: 56 },
        { label: "Lote / Fabricante", width: 38 },
        { label: "Validade", width: 21 },
        { label: "Localização", width: 28 },
        { label: "Situação", width: 22 },
        { label: "Saldo Sistema", width: 46 },
        { label: "Qtd. Física / Conferência", width: 42 },
      ];
      rows = relInventario.map((l) => [
        l.produtoCodigo || "—",
        `${l.produtoNome || "—"}\n${l.categoria || ""}${l.controleEspecial ? " · Controlado" : ""}`.trim(),
        `${l.numeroLote || "—"}\n${l.fabricante || "—"}`,
        formatDateBr(l.dataValidade),
        l.localizacaoArmazenamento || "—",
        SITUACAO_LOTE_META[l.situacao]?.label || l.situacao || "—",
        formatSaldoLoteResumo(l),
        "",
      ]);
    } else if (abaAlvo === "solicitacoes") {
      resumoTexto = `Período: ${formatDateBr(dataInicio)} a ${formatDateBr(dataFim)} · Total: ${
        relSolicitacoes?.totalSolicitacoes ?? 0
      } · Contingências aguardando comprovação: ${
        relSolicitacoes?.contingenciasARegularizar48h ?? 0
      } · Não retiradas: ${
        relSolicitacoes?.canceladasNaoRetirada ?? 0
      } · Devoluções conferidas: ${relSolicitacoes?.totalDevolucoesConferidas ?? 0}`;
      columns = [
        { label: "Protocolo / Data", width: 42 },
        { label: "Categoria", width: 36 },
        { label: "Status", width: 44 },
        { label: "Solicitante", width: 54 },
        { label: "Setor", width: 42 },
        { label: "Paciente", width: 40 },
        { label: "Itens", width: 15 },
      ];
      rows = (relSolicitacoes?.solicitacoes || []).map((r) => [
        `${r.numeroProtocolo}\n${formatDateTimeBr(r.dataCriacao)}`,
        `${CATEGORIA_SOLICITACAO_META[r.categoria]?.label || r.categoria}${
          r.contingencia ? "\n[Contingência]" : ""
        }`,
        STATUS_SOLICITACAO_META[r.status]?.label || r.status,
        `${r.medicoNome || "—"}${r.medicoCrmv ? `\n${r.medicoCrmv}` : ""}`,
        r.setor || "—",
        r.animalNome || "Sem paciente",
        String(r.quantidadeItens ?? 0),
      ]);
    } else if (abaAlvo === "movimentacoes") {
      resumoTexto = `Período: ${formatDateBr(dataInicio)} a ${formatDateBr(dataFim)} · Movimentações listadas: ${relMovimentacoes.length}`;
      columns = [
        { label: "Data / Hora", width: 34 },
        { label: "Tipo", width: 38 },
        { label: "Produto / Lote", width: 64 },
        { label: "Qtd (Saldo)", width: 36 },
        { label: "Responsável", width: 40 },
        { label: "Motivo", width: 61 },
      ];
      rows = relMovimentacoes.map((m) => [
        formatDateTimeBr(m.dataHora),
        m.tipoMovimentacao || "—",
        `${m.produtoCodigo} — ${m.produtoNome}\nLote ${m.numeroLote}`,
        `${formatQtd(m.quantidade)} ${m.unidadeMedida || ""} (${formatQtd(m.saldoAnterior)} -> ${formatQtd(m.saldoPosterior)})`.trim(),
        m.usuarioNome || "—",
        m.motivo || "—",
      ]);
    } else if (abaAlvo === "devolucoes") {
      resumoTexto = `Período: ${formatDateBr(dataInicio)} a ${formatDateBr(dataFim)} · Conferências de devolução: ${relDevolucoes.length}`;
      columns = [
        { label: "Data / Protocolo", width: 40 },
        { label: "Solicitante / Setor", width: 46 },
        { label: "Produto / Lote", width: 60 },
        { label: "Destinação", width: 42 },
        { label: "Qtd", width: 22 },
        { label: "Receituário / Prazo", width: 36 },
        { label: "Farmacêutico", width: 27 },
      ];
      rows = relDevolucoes.map((d) => [
        `${formatDateTimeBr(d.dataRegistro)}\n${d.numeroProtocolo || "—"}`,
        `${d.medicoNome || "—"}${d.setor ? `\n${d.setor}` : ""}`,
        `${d.produtoNome}\nLote ${d.numeroLote}`,
        DESTINACAO_ITEM_META[d.destinacao]?.label || d.destinacao,
        `${formatQtd(d.quantidade)} ${d.unidadeMedida || ""}`.trim(),
        `${d.numeroReceituario ? `Rec.: ${d.numeroReceituario}\n` : ""}${
          d.regularizadoNoPrazo ? "No prazo" : "Fora do prazo"
        }`,
        d.farmaceuticoNome || "—",
      ]);
    } else {
      resumoTexto = `Período: ${formatDateBr(dataInicio)} a ${formatDateBr(dataFim)} · Registros: ${
        relControlados?.totalRegistros ?? 0
      } · Entradas: ${formatQtd(relControlados?.totalEntradas ?? 0)} · Dispensações: ${formatQtd(
        relControlados?.totalDispensacoes ?? 0
      )} · Devoluções: ${formatQtd(
        relControlados?.totalDevolucoesReintegradas ?? 0
      )} · Descartes: ${formatQtd(relControlados?.totalDescartesOuPerdas ?? 0)}`;
      columns = [
        { label: "Data / Hora", width: 32 },
        { label: "Evento", width: 30 },
        { label: "Medicamento / Lote / Val.", width: 58 },
        { label: "Qtd", width: 21 },
        { label: "Receituário / Prot.", width: 38 },
        { label: "Médico / Paciente", width: 56 },
        { label: "Farmacêutico", width: 38 },
      ];
      rows = (relControlados?.registros || []).map((c) => [
        formatDateTimeBr(c.dataHora),
        c.tipoEvento || "—",
        `${c.produtoNome}\nLote ${c.numeroLote} · Val. ${formatDateBr(c.dataValidade)}`,
        `${formatQtd(c.quantidade)} ${c.unidadeMedida || ""}`.trim(),
        `${c.numeroReceituario || "—"}${c.protocolo ? `\n${c.protocolo}` : ""}`,
        `${c.medicoNome ? `${c.medicoNome}${c.medicoCrmv ? ` (${c.medicoCrmv})` : ""}` : "—"}${
          c.pacienteNome ? `\nPac.: ${c.pacienteNome}` : ""
        }`,
        c.responsavelFarmacia || "—",
      ]);
    }

    const resumoLinhas = doc.splitTextToSize(resumoTexto, contentWidth);
    doc.text(resumoLinhas, marginX, y);
    y += resumoLinhas.length * 4.5 + 3;

    const drawTableHeader = (startY) => {
      doc.setFillColor(238, 248, 243);
      doc.setDrawColor(191, 224, 207);
      doc.rect(marginX, startY, contentWidth, 7.5, "FD");
      doc.setFont("helvetica", "bold");
      doc.setFontSize(8.2);
      doc.setTextColor(31, 41, 55);
      let x = marginX;
      columns.forEach((col) => {
        doc.text(col.label, x + 1.8, startY + 5);
        x += col.width;
      });
      doc.setFont("helvetica", "normal");
      return startY + 7.5;
    };

    if (rows.length === 0) {
      doc.setFontSize(9);
      doc.text("Nenhum registro encontrado para os filtros aplicados.", marginX, y + 4);
    } else {
      y = drawTableHeader(y);
      doc.setFont("helvetica", "normal");
      doc.setFontSize(8);

      rows.forEach((rowCells) => {
        const wrapped = columns.map((col, idx) =>
          doc.splitTextToSize(String(rowCells[idx] ?? ""), col.width - 3.2)
        );
        const maxLines = Math.max(...wrapped.map((arr) => Math.max(arr.length, 1)), 1);
        const minRowH = abaAlvo === "inventario" ? 9 : 7;
        const rowHeight = Math.max(minRowH, maxLines * 4 + 3);

        if (y + rowHeight > pageBottom) {
          doc.addPage("a4", "landscape");
          addHeader();
          y = drawTableHeader(24);
          doc.setFont("helvetica", "normal");
          doc.setFontSize(8);
        }

        doc.setDrawColor(220, 226, 223);
        doc.rect(marginX, y, contentWidth, rowHeight, "S");
        let x = marginX;
        columns.forEach((col, idx) => {
          if (idx > 0) {
            doc.line(x, y, x, y + rowHeight);
          }
          if (wrapped[idx].length > 0 && wrapped[idx][0] !== "") {
            doc.text(wrapped[idx], x + 1.6, y + 4.2);
          }
          x += col.width;
        });
        y += rowHeight;
      });
    }

    if (abaAlvo === "inventario") {
      if (y + 22 > pageBottom) {
        doc.addPage("a4", "landscape");
        addHeader();
        y = 30;
      }
      y += 12;
      doc.setDrawColor(107, 114, 128);
      doc.line(marginX, y, marginX + 95, y);
      doc.line(marginX + 125, y, marginX + 220, y);
      y += 4.5;
      doc.setFontSize(8.5);
      doc.text("Farmacêutico Responsável pela Conferência (Nome / CRF)", marginX, y);
      doc.text("Data da Conferência Física e Assinatura", marginX + 125, y);
    }

    const totalPages = doc.internal.getNumberOfPages();
    for (let i = 1; i <= totalPages; i += 1) {
      doc.setPage(i);
      doc.setDrawColor(220, 226, 223);
      doc.line(marginX, 199, pageWidth - marginX, 199);
      doc.setFontSize(7.8);
      doc.setTextColor(107, 114, 128);
      doc.text(`Emitido pelo GestãoHVU (SFAR) em ${emitidoEm}`, marginX, 204);
      doc.text(`Página ${i} de ${totalPages}`, pageWidth - marginX, 204, { align: "right" });
    }

    const nomeArquivo =
      abaAlvo === "inventario"
        ? `sfar-inventario-estoque-${dataFim}.pdf`
        : `sfar-${abaAlvo}-${dataInicio}-a-${dataFim}.pdf`;
    doc.save(nomeArquivo);
    toast.success("Relatório PDF (A4) gerado com sucesso.");
  };

  const inventarioColumns = [
    {
      key: "produtoCodigo",
      label: "Código",
      render: (l) => <strong>{l.produtoCodigo}</strong>,
    },
    {
      key: "produtoNome",
      label: "Produto / Categoria",
      render: (l) => (
        <div>
          <div style={{ fontWeight: 600 }}>{l.produtoNome}</div>
          <div style={{ fontSize: 12, color: "#6B7280" }}>
            {l.categoria} · {l.unidadeMedida}
            {l.controleEspecial ? " · Controle especial" : ""}
          </div>
        </div>
      ),
    },
    {
      key: "numeroLote",
      label: "Lote / Fabricante",
      render: (l) => (
        <div>
          <div style={{ fontWeight: 600 }}>{l.numeroLote}</div>
          <div style={{ fontSize: 12, color: "#6B7280" }}>{l.fabricante}</div>
        </div>
      ),
    },
    {
      key: "dataValidade",
      label: "Validade",
      render: (l) => formatDateBr(l.dataValidade),
    },
    {
      key: "localizacaoArmazenamento",
      label: "Localização",
      render: (l) => l.localizacaoArmazenamento || "—",
    },
    {
      key: "situacao",
      label: "Situação",
      render: (l) => {
        const meta = SITUACAO_LOTE_META[l.situacao] || { label: l.situacao, tone: "neutral" };
        return <StatusBadge tone={meta.tone}>{meta.label}</StatusBadge>;
      },
    },
    {
      key: "quantidadeAtual",
      label: "Saldo Sistema",
      align: "right",
      render: (l) => <strong>{formatSaldoLoteResumo(l)}</strong>,
    },
  ];

  const solColumns = [
    {
      key: "numeroProtocolo",
      label: "Protocolo",
      render: (r) => (
        <div>
          <strong>{r.numeroProtocolo}</strong>
          <div style={{ fontSize: 12, color: "#6B7280" }}>{formatDateTimeBr(r.dataCriacao)}</div>
        </div>
      ),
    },
    {
      key: "categoria",
      label: "Categoria",
      render: (r) => (
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          <StatusBadge tone={CATEGORIA_SOLICITACAO_META[r.categoria]?.tone || "neutral"}>
            {CATEGORIA_SOLICITACAO_META[r.categoria]?.label || r.categoria}
          </StatusBadge>
          {r.contingencia && <StatusBadge tone="warning">Contingência</StatusBadge>}
        </div>
      ),
    },
    {
      key: "medicoNome",
      label: "Médico / Setor",
      render: (r) => (
        <div>
          <div>{r.medicoNome}</div>
          <div style={{ fontSize: 12, color: "#6B7280" }}>
            {[r.medicoCrmv, r.setor].filter(Boolean).join(" · ") || "—"}
          </div>
        </div>
      ),
    },
    {
      key: "status",
      label: "Status",
      render: (r) => (
        <StatusBadge tone={STATUS_SOLICITACAO_META[r.status]?.tone || "neutral"}>
          {STATUS_SOLICITACAO_META[r.status]?.label || r.status}
        </StatusBadge>
      ),
    },
    {
      key: "quantidadeItens",
      label: "Itens",
      align: "right",
      render: (r) => <strong>{r.quantidadeItens}</strong>,
    },
  ];

  const movColumns = [
    { key: "dataHora", label: "Data / Hora", render: (m) => formatDateTimeBr(m.dataHora) },
    {
      key: "tipoMovimentacao",
      label: "Tipo",
      render: (m) => <StatusBadge tone="info">{m.tipoMovimentacao}</StatusBadge>,
    },
    {
      key: "produtoNome",
      label: "Produto / Lote",
      render: (m) => (
        <div>
          <strong>{m.produtoNome}</strong>
          <div style={{ fontSize: 12, color: "#6B7280" }}>
            {m.produtoCodigo} · Lote {m.numeroLote}
          </div>
        </div>
      ),
    },
    {
      key: "quantidade",
      label: "Qtd (Saldo)",
      render: (m) => (
        <span>
          <strong>
            {formatQtd(m.quantidade)} {m.unidadeMedida || ""}
          </strong>{" "}
          ({formatQtd(m.saldoAnterior)} → {formatQtd(m.saldoPosterior)})
        </span>
      ),
    },
    { key: "usuarioNome", label: "Responsável" },
    { key: "motivo", label: "Motivo" },
  ];

  const devColumns = [
    { key: "dataRegistro", label: "Data", render: (d) => formatDateTimeBr(d.dataRegistro) },
    { key: "numeroProtocolo", label: "Protocolo" },
    {
      key: "medicoNome",
      label: "Médico / Setor",
      render: (d) => (
        <div>
          <div>{d.medicoNome}</div>
          {d.setor && <div style={{ fontSize: 12, color: "#6B7280" }}>{d.setor}</div>}
        </div>
      ),
    },
    {
      key: "produtoNome",
      label: "Produto / Lote",
      render: (d) => `${d.produtoNome} (${d.numeroLote})`,
    },
    {
      key: "destinacao",
      label: "Destinação",
      render: (d) => (
        <StatusBadge tone={DESTINACAO_ITEM_META[d.destinacao]?.tone || "neutral"}>
          {DESTINACAO_ITEM_META[d.destinacao]?.label || d.destinacao}
        </StatusBadge>
      ),
    },
    {
      key: "quantidade",
      label: "Qtd",
      render: (d) => `${formatQtd(d.quantidade)} ${d.unidadeMedida || ""}`.trim(),
    },
    {
      key: "regularizadoNoPrazo",
      label: "Prazo",
      render: (d) => (
        <StatusBadge tone={d.regularizadoNoPrazo ? "success" : "warning"}>
          {d.regularizadoNoPrazo ? "No prazo" : "Fora do prazo"}
        </StatusBadge>
      ),
    },
  ];

  const ctrlColumns = [
    { key: "dataHora", label: "Data / Hora", render: (c) => formatDateTimeBr(c.dataHora) },
    {
      key: "tipoEvento",
      label: "Evento",
      render: (c) => <StatusBadge tone="purple">{c.tipoEvento}</StatusBadge>,
    },
    {
      key: "produtoNome",
      label: "Medicamento / Lote",
      render: (c) => (
        <div>
          <strong>{c.produtoNome}</strong>
          <div style={{ fontSize: 12, color: "#6B7280" }}>
            Lote {c.numeroLote} · Val.: {formatDateBr(c.dataValidade)}
          </div>
        </div>
      ),
    },
    {
      key: "quantidade",
      label: "Qtd",
      render: (c) => (
        <strong>
          {formatQtd(c.quantidade)} {c.unidadeMedida || ""}
        </strong>
      ),
    },
    {
      key: "numeroReceituario",
      label: "Receituário / Protocolo",
      render: (c) => (
        <div>
          <div>{c.numeroReceituario || "—"}</div>
          {c.protocolo && <div style={{ fontSize: 12, color: "#6B7280" }}>{c.protocolo}</div>}
        </div>
      ),
    },
    {
      key: "medicoNome",
      label: "Médico / Paciente",
      render: (c) => (
        <div>
          <div>{c.medicoNome ? `${c.medicoNome} (${c.medicoCrmv || "—"})` : "—"}</div>
          {c.pacienteNome && (
            <div style={{ fontSize: 12, color: "#6B7280" }}>
              Paciente: {c.pacienteNome} {c.pacienteProntuario ? `(${c.pacienteProntuario})` : ""}
            </div>
          )}
        </div>
      ),
    },
    { key: "responsavelFarmacia", label: "Farmacêutico" },
  ];

  return (
    <>
      <PageHeader
        icon="chart"
        title="Relatórios Gerenciais & Livro de Controlados"
        subtitle="Analise solicitações, contingências, movimentações de estoque, devoluções e extrato de controlados por período."
        actions={
          <>
            <SfarButton
              variant="primary"
              icon="clipboardCheck"
              onClick={() => handleExportarPdf("inventario")}
            >
              PDF Inventário Atual
            </SfarButton>
            <SfarButton variant="secondary" icon="filePdf" onClick={() => handleExportarPdf(aba)}>
              Exportar PDF (Aba)
            </SfarButton>
            <SfarButton variant="secondary" icon="fileExport" onClick={handleExportarExcel}>
              Exportar Excel
            </SfarButton>
            <SfarButton variant="secondary" icon="print" onClick={() => window.print()}>
              Imprimir
            </SfarButton>
          </>
        }
      />

      {/* Filtros */}
      <FilterBar>
        <input
          type="date"
          className={ui.selectInput}
          aria-label="Data inicial"
          value={dataInicio}
          onChange={(e) => setDataInicio(e.target.value)}
        />
        <input
          type="date"
          className={ui.selectInput}
          aria-label="Data final"
          value={dataFim}
          onChange={(e) => setDataFim(e.target.value)}
        />
        <select
          className={ui.selectInput}
          aria-label="Filtrar por médico"
          value={medicoId}
          onChange={(e) => setMedicoId(e.target.value)}
        >
          <option value="">Todos os médicos</option>
          {medicos.map((m) => (
            <option key={m.id} value={m.id}>
              {m.nome}
            </option>
          ))}
        </select>

        {(aba === "solicitacoes" || aba === "devolucoes") && (
          <>
            <input
              type="text"
              list="sfar-rel-setores-list"
              className={ui.selectInput}
              style={{ minWidth: 175 }}
              aria-label="Filtrar por setor"
              placeholder="Filtrar por setor..."
              value={setor}
              onChange={(e) => setSetor(e.target.value)}
            />
            <datalist id="sfar-rel-setores-list">
              {setoresSugestoes.map((s) => (
                <option key={s} value={s} />
              ))}
            </datalist>
          </>
        )}

        {aba === "inventario" && (
          <>
            <select
              className={ui.selectInput}
              aria-label="Situação do lote"
              value={situacaoInventario}
              onChange={(e) => setSituacaoInventario(e.target.value)}
            >
              <option value="">Todas as situações</option>
              <option value="DISPONIVEL">Disponível</option>
              <option value="QUARENTENA">Quarentena</option>
              <option value="VENCIDO">Vencido</option>
              <option value="ESGOTADO">Esgotado</option>
            </select>
            <label className={ui.checkboxRow} style={{ padding: "0 6px" }}>
              <input
                type="checkbox"
                checked={somenteComSaldo}
                onChange={(e) => setSomenteComSaldo(e.target.checked)}
              />
              <span>Somente lotes com saldo (&gt; 0)</span>
            </label>
          </>
        )}

        {aba === "solicitacoes" && (
          <>
            <select
              className={ui.selectInput}
              aria-label="Categoria"
              value={categoria}
              onChange={(e) => setCategoria(e.target.value)}
            >
              <option value="">Todas as categorias</option>
              <option value="GERAL">Geral</option>
              <option value="MEDICAMENTOS_CONTROLADOS">Controlados</option>
              <option value="KIT_CIRURGICO">Kits Cirúrgicos</option>
            </select>
            <select
              className={ui.selectInput}
              aria-label="Status"
              value={status}
              onChange={(e) => setStatus(e.target.value)}
            >
              <option value="">Todos os status</option>
              {Object.entries(STATUS_SOLICITACAO_META).map(([k, v]) => (
                <option key={k} value={k}>
                  {v.label}
                </option>
              ))}
            </select>
            <label className={ui.checkboxRow} style={{ padding: "0 6px" }}>
              <input
                type="checkbox"
                checked={somenteContingencia}
                onChange={(e) => setSomenteContingencia(e.target.checked)}
              />
              <span>Somente contingência</span>
            </label>
          </>
        )}

        {(aba === "movimentacoes" || aba === "controlados") && (
          <select
            className={ui.selectInput}
            aria-label="Produto"
            value={produtoId}
            onChange={(e) => setProdutoId(e.target.value)}
          >
            <option value="">Todos os produtos</option>
            {produtos
              .filter((p) => (aba === "controlados" ? p.controleEspecial : true))
              .map((p) => (
                <option key={p.id} value={p.id}>
                  {p.codigo} — {p.nome}
                </option>
              ))}
          </select>
        )}

        {aba === "movimentacoes" && (
          <select
            className={ui.selectInput}
            aria-label="Tipo de movimentação"
            value={tipoMovimentacao}
            onChange={(e) => setTipoMovimentacao(e.target.value)}
          >
            <option value="">Todos os tipos</option>
            {TIPOS_MOVIMENTACAO.map((t) => (
              <option key={t} value={t}>
                {t}
              </option>
            ))}
          </select>
        )}

        {aba === "devolucoes" && (
          <select
            className={ui.selectInput}
            aria-label="Destinação"
            value={destinacao}
            onChange={(e) => setDestinacao(e.target.value)}
          >
            <option value="">Todas as destinações</option>
            {Object.entries(DESTINACAO_ITEM_META).map(([k, v]) => (
              <option key={k} value={k}>
                {v.label}
              </option>
            ))}
          </select>
        )}

        <SfarButton variant="primary" icon="filter" onClick={carregar}>
          Aplicar
        </SfarButton>
        <SfarButton variant="ghost" icon="close" onClick={handleLimparFiltros}>
          Limpar
        </SfarButton>
      </FilterBar>

      {/* 4 KPIs Gerenciais */}
      <div className={ui.kpiGrid}>
        <KpiCard
          label="Solicitações no período"
          value={loading ? "..." : relSolicitacoes?.totalSolicitacoes ?? 0}
          hint={`${relSolicitacoes?.totalMovimentacoesPeriodo ?? 0} movimentação(ões) · ${relSolicitacoes?.totalDevolucoesConferidas ?? 0} conferência(s)`}
          icon="clipboardList"
          tone="primary"
        />
        <KpiCard
          label="Contingências pendentes"
          value={loading ? "..." : relSolicitacoes?.contingenciasARegularizar48h ?? 0}
          hint="Aguardando comprovação da farmácia"
          icon="clock"
          tone="warning"
        />
        <KpiCard
          label="Devoluções conferidas"
          value={loading ? "..." : relSolicitacoes?.totalDevolucoesConferidas ?? 0}
          hint="Conferências registradas no período"
          icon="rotateLeft"
          tone="info"
        />
        <KpiCard
          label="Canceladas por não retirada"
          value={loading ? "..." : relSolicitacoes?.canceladasNaoRetirada ?? 0}
          hint="Estornadas automaticamente ao estoque"
          icon="calendarXmark"
          tone="purple"
        />
      </div>

      {/* Gráficos Recharts (Solicitações por semana & Itens mais solicitados) */}
      {aba === "solicitacoes" && (
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(340px, 1fr))",
            gap: 18,
            marginBottom: 22,
          }}
        >
          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 18,
            }}
          >
            <h3 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
              Solicitações por Semana (Geral × Contingência)
            </h3>
            <div style={{ width: "100%", height: 240 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={relSolicitacoes?.serieSemanal || []}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E5E7EB" />
                  <XAxis dataKey="semanaLabel" fontSize={12} />
                  <YAxis allowDecimals={false} fontSize={12} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="geral" name="Regulares" fill="#327053" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="contingencia" name="Contingência" fill="#D97706" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </section>

          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 18,
            }}
          >
            <h3 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
              Itens Mais Solicitados no Período
            </h3>
            <div style={{ width: "100%", height: 240 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={relSolicitacoes?.topItensSolicitados || []}
                  layout="vertical"
                  margin={{ left: 10, right: 16 }}
                >
                  <CartesianGrid strokeDasharray="3 3" stroke="#E5E7EB" />
                  <XAxis type="number" allowDecimals={false} fontSize={12} />
                  <YAxis type="category" dataKey="produtoNome" width={130} fontSize={11} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="totalSolicitado" name="Solicitado" fill="#2563EB" radius={[0, 4, 4, 0]} />
                  <Bar dataKey="totalDispensado" name="Dispensado" fill="#327053" radius={[0, 4, 4, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </section>
        </div>
      )}

      {/* Abas das Tabelas */}
      <div
        role="tablist"
        aria-label="Seções do relatório"
        style={{
          display: "flex",
          gap: 8,
          flexWrap: "wrap",
          marginBottom: 16,
          borderBottom: "1px solid #E5E7EB",
          paddingBottom: 12,
        }}
      >
        {ABAS.map((item) => (
          <SfarButton
            key={item.key}
            size="sm"
            variant={aba === item.key ? "primary" : "ghost"}
            icon={item.icon}
            onClick={() => setAba(item.key)}
          >
            {item.label}
          </SfarButton>
        ))}
      </div>

      {aba === "solicitacoes" && (
        <DataTable
          columns={solColumns}
          data={relSolicitacoes?.solicitacoes || []}
          loading={loading}
          emptyTitle="Nenhuma solicitação no período"
          emptyDescription="Ajuste os filtros de período, categoria ou médico para consultar outros registros."
        />
      )}

      {aba === "movimentacoes" && (
        <DataTable
          columns={movColumns}
          data={relMovimentacoes}
          loading={loading}
          emptyTitle="Nenhuma movimentação no período"
          emptyDescription="Não foram encontradas movimentações de estoque para os filtros informados."
        />
      )}

      {aba === "devolucoes" && (
        <DataTable
          columns={devColumns}
          data={relDevolucoes}
          loading={loading}
          emptyTitle="Nenhuma conferência de devolução no período"
          emptyDescription="Não há conferências de devolução registradas para os critérios informados."
        />
      )}

      {aba === "controlados" && (
        <>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap", marginBottom: 12 }}>
            <StatusBadge tone="purple" icon="shield">
              Registros auditáveis: {relControlados?.totalRegistros ?? 0}
            </StatusBadge>
            <StatusBadge tone="info">
              Entradas: {formatQtd(relControlados?.totalEntradas ?? 0)}
            </StatusBadge>
            <StatusBadge tone="success">
              Dispensações: {formatQtd(relControlados?.totalDispensacoes ?? 0)}
            </StatusBadge>
            <StatusBadge tone="warning">
              Devoluções reintegradas: {formatQtd(relControlados?.totalDevolucoesReintegradas ?? 0)}
            </StatusBadge>
            <StatusBadge tone="danger">
              Descartes/Perdas: {formatQtd(relControlados?.totalDescartesOuPerdas ?? 0)}
            </StatusBadge>
          </div>
          <DataTable
            columns={ctrlColumns}
            data={relControlados?.registros || []}
            rowKey={(item, idx) =>
              `${item.tipoEvento || "EV"}-${item.dataHora || ""}-${item.produtoCodigo || ""}-${item.numeroLote || ""}-${idx}`
            }
            loading={loading}
            emptyTitle="Nenhum movimento de medicamento controlado no período"
            emptyDescription="O livro auditável consolida entradas, dispensações com receituário, devoluções e descartes de medicamentos de controle especial."
          />
        </>
      )}

      {aba === "inventario" && (
        <>
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              gap: 10,
              flexWrap: "wrap",
              marginBottom: 12,
            }}
          >
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <StatusBadge tone="primary" icon="boxes">
                Lotes listados: {relInventario.length}
              </StatusBadge>
              <StatusBadge tone="success">
                Embalagens fechadas:{" "}
                {relInventario.reduce((acc, l) => acc + Number(l.quantidadeAtual || 0), 0)}
                {relInventario.some((l) => Number(l.conteudoAbertoAtual || 0) > 0)
                  ? ` · ${relInventario.filter((l) => Number(l.conteudoAbertoAtual || 0) > 0).length} lote(s) com frasco aberto`
                  : ""}
              </StatusBadge>
            </div>
            <SfarButton
              size="sm"
              variant="primary"
              icon="filePdf"
              onClick={() => handleExportarPdf("inventario")}
            >
              Baixar PDF para Conferência Física (A4)
            </SfarButton>
          </div>
          <DataTable
            columns={inventarioColumns}
            data={relInventario}
            rowKey={(l) => l.loteId}
            loading={loading}
            emptyTitle="Nenhum lote encontrado no estoque"
            emptyDescription="Ajuste os filtros de situação ou desmarque 'Somente lotes com saldo' para visualizar todos os lotes."
            footerText={`${relInventario.length} lote(s) incluído(s) no inventário atual`}
          />
        </>
      )}
    </>
  );
}

export default RelatoriosSfarManager;
