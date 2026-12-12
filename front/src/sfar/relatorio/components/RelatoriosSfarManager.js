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
import { listarMedicosSfar } from "../../solicitacao/services/solicitacaoService";
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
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
  SETORES_HVU,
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
  const [loading, setLoading] = useState(true);

  const [relSolicitacoes, setRelSolicitacoes] = useState(null);
  const [relMovimentacoes, setRelMovimentacoes] = useState([]);
  const [relDevolucoes, setRelDevolucoes] = useState([]);
  const [relControlados, setRelControlados] = useState(null);

  useEffect(() => {
    Promise.all([
      listarMedicosSfar().catch(() => []),
      listarOpcoesProdutos().catch(() => []),
    ]).then(([meds, prods]) => {
      setMedicos(Array.isArray(meds) ? meds : []);
      setProdutos(Array.isArray(prods) ? prods : []);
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
      const [solData, movData, devData, ctrlData] = await Promise.all([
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
      ]);
      setRelSolicitacoes(solData);
      setRelMovimentacoes(Array.isArray(movData) ? movData : []);
      setRelDevolucoes(Array.isArray(devData) ? devData : []);
      setRelControlados(ctrlData);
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
        m.quantidade,
        m.saldoAnterior,
        m.saldoPosterior,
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
        d.quantidade,
        d.numeroReceituario || "",
        d.regularizadoNoPrazo ? "No prazo" : "Fora do prazo",
        d.farmaceuticoNome,
      ]);
      downloadCsvFile(
        `sfar-devolucoes-${dataInicio}-a-${dataFim}.csv`,
        ["Data", "Protocolo", "Médico", "Setor", "Produto", "Lote", "Destinação", "Qtd", "Receituário", "Prazo", "Farmacêutico"],
        rows
      );
    } else {
      const rows = (relControlados?.registros || []).map((c) => [
        formatDateTimeBr(c.dataHora),
        c.tipoEvento,
        c.produtoCodigo,
        c.produtoNome,
        c.numeroLote,
        formatDateBr(c.dataValidade),
        c.quantidade,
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
    }
    toast.success("Planilha CSV/Excel exportada com sucesso.");
  };

  const handleExportarPdf = () => {
    const doc = new jsPDF({ orientation: "landscape", unit: "mm", format: "a4" });
    doc.setFillColor(50, 112, 83);
    doc.rect(0, 0, 297, 20, "F");
    doc.setTextColor(255, 255, 255);
    doc.setFontSize(13);
    const tituloAba = ABAS.find((a) => a.key === aba)?.label || "Relatório SFAR";
    doc.text(`HVU / UFAPE — Farmácia Hospitalar (SFAR) · ${tituloAba}`, 12, 12);
    doc.setTextColor(31, 41, 55);
    doc.setFontSize(9.5);
    doc.text(`Período: ${formatDateBr(dataInicio)} a ${formatDateBr(dataFim)}`, 12, 27);

    let y = 34;
    let linhasTexto = [];
    if (aba === "solicitacoes") {
      doc.text(
        `Total: ${relSolicitacoes?.totalSolicitacoes ?? 0} | A regularizar 48h: ${relSolicitacoes?.contingenciasARegularizar48h ?? 0} | Contingências suspensas: ${relSolicitacoes?.contingenciasSuspensas ?? 0} | Não retiradas: ${relSolicitacoes?.canceladasNaoRetirada ?? 0}`,
        12,
        y
      );
      y += 7;
      linhasTexto = (relSolicitacoes?.solicitacoes || []).map(
        (r) =>
          `${r.numeroProtocolo} | ${formatDateTimeBr(r.dataCriacao)} | ${CATEGORIA_SOLICITACAO_META[r.categoria]?.label || r.categoria} | ${STATUS_SOLICITACAO_META[r.status]?.label || r.status} | Méd.: ${r.medicoNome}${r.setor ? ` | Setor: ${r.setor}` : ""}${r.contingencia ? " [CONTINGÊNCIA]" : ""}`
      );
    } else if (aba === "movimentacoes") {
      linhasTexto = relMovimentacoes.map(
        (m) =>
          `${formatDateTimeBr(m.dataHora)} | ${m.tipoMovimentacao} | ${m.produtoCodigo} ${m.produtoNome} | Lote ${m.numeroLote} | Qtd: ${m.quantidade} (${m.saldoAnterior} -> ${m.saldoPosterior}) | ${m.usuarioNome}`
      );
    } else if (aba === "devolucoes") {
      linhasTexto = relDevolucoes.map(
        (d) =>
          `${formatDateTimeBr(d.dataRegistro)} | ${d.numeroProtocolo} | ${d.produtoNome} (Lote ${d.numeroLote}) | ${DESTINACAO_ITEM_META[d.destinacao]?.label || d.destinacao} | Qtd: ${d.quantidade}${d.numeroReceituario ? ` | Rec.: ${d.numeroReceituario}` : ""}`
      );
    } else {
      doc.text(
        `Registros: ${relControlados?.totalRegistros ?? 0} | Entradas: ${relControlados?.totalEntradas ?? 0} | Dispensações: ${relControlados?.totalDispensacoes ?? 0} | Devoluções: ${relControlados?.totalDevolucoesReintegradas ?? 0} | Descartes: ${relControlados?.totalDescartesOuPerdas ?? 0}`,
        12,
        y
      );
      y += 7;
      linhasTexto = (relControlados?.registros || []).map(
        (c) =>
          `${formatDateTimeBr(c.dataHora)} | ${c.tipoEvento} | ${c.produtoNome} (Lote ${c.numeroLote}) | Qtd: ${c.quantidade}${c.numeroReceituario ? ` | Rec.: ${c.numeroReceituario}` : ""}${c.medicoNome ? ` | Méd.: ${c.medicoNome} (${c.medicoCrmv || ""})` : ""}`
      );
    }

    doc.setFontSize(8.5);
    if (linhasTexto.length === 0) {
      doc.text("Nenhum registro encontrado para os filtros aplicados.", 12, y);
    } else {
      linhasTexto.forEach((linha) => {
        const parts = doc.splitTextToSize(linha, 272);
        if (y + parts.length * 4.5 > 198) {
          doc.addPage();
          y = 16;
        }
        doc.text(parts, 12, y);
        y += parts.length * 4.5 + 1;
      });
    }

    doc.save(`sfar-${aba}-${dataInicio}-a-${dataFim}.pdf`);
    toast.success("Relatório PDF gerado com sucesso.");
  };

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
          <strong>{m.quantidade}</strong> ({m.saldoAnterior} → {m.saldoPosterior})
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
    { key: "quantidade", label: "Qtd" },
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
    { key: "quantidade", label: "Qtd", render: (c) => <strong>{c.quantidade}</strong> },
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
            <SfarButton variant="secondary" icon="filePdf" onClick={handleExportarPdf}>
              Exportar PDF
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
          <select
            className={ui.selectInput}
            aria-label="Filtrar por setor"
            value={setor}
            onChange={(e) => setSetor(e.target.value)}
          >
            <option value="">Todos os setores</option>
            {SETORES_HVU.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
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
          label="A regularizar em até 48h úteis"
          value={loading ? "..." : relSolicitacoes?.contingenciasARegularizar48h ?? 0}
          hint="Contingências abertas dentro do prazo"
          icon="clock"
          tone="warning"
        />
        <KpiCard
          label="Contingências suspensas"
          value={loading ? "..." : relSolicitacoes?.contingenciasSuspensas ?? 0}
          hint="Contingências com prazo de 48h vencido"
          icon="warning"
          tone="danger"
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
            <StatusBadge tone="info">Entradas: {relControlados?.totalEntradas ?? 0}</StatusBadge>
            <StatusBadge tone="success">
              Dispensações: {relControlados?.totalDispensacoes ?? 0}
            </StatusBadge>
            <StatusBadge tone="warning">
              Devoluções reintegradas: {relControlados?.totalDevolucoesReintegradas ?? 0}
            </StatusBadge>
            <StatusBadge tone="danger">
              Descartes/Perdas: {relControlados?.totalDescartesOuPerdas ?? 0}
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
    </>
  );
}

export default RelatoriosSfarManager;
