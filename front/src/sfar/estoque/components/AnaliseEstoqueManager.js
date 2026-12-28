import React, { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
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
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
import {
  listarLotesEstoque,
  listarLotesOciosos,
  buscarIndicadoresEstoque,
  listarMovimentacoesEstoque,
  alterarSituacaoLote,
  alterarValidadeLote,
  ajustarInventarioLote,
  registrarBaixaEspecialLote,
} from "../services/estoqueService";
import {
  SITUACAO_LOTE_META,
  TIPO_MOVIMENTACAO_META,
  formatDateBr,
  formatDateTimeBr,
  formatCurrencyBRL,
  formatQtd,
  parseNumeroDecimal,
  validateAjusteInventarioForm,
  validateBaixaEspecialForm,
  extractApiErrorMessage,
} from "../utils/estoqueUtils";
import EntradaAvulsaModal from "./EntradaAvulsaModal";

const TABS = [
  { key: "lotes", label: "Lotes em Estoque", icon: "boxes" },
  { key: "movimentacoes", label: "Movimentações", icon: "clockRotateLeft" },
  { key: "ociosos", label: "Ociosos e Inservíveis", icon: "boxOpen" },
];

function AnaliseEstoqueManager() {
  const router = useRouter();
  const [abaAtiva, setAbaAtiva] = useState("lotes");

  const [indicadores, setIndicadores] = useState({
    totalProdutosComLote: 0,
    totalLotesAtivos: 0,
    lotesVencidos: 0,
    lotesVencendo60Dias: 0,
    produtosAbaixoMinimo: 0,
    lotesOciosos: 0,
  });
  const [loadingIndicadores, setLoadingIndicadores] = useState(true);

  const [lotes, setLotes] = useState([]);
  const [loadingLotes, setLoadingLotes] = useState(true);
  const [termo, setTermo] = useState("");
  const [categoria, setCategoria] = useState("");
  const [situacao, setSituacao] = useState("");
  const [estoqueBaixo, setEstoqueBaixo] = useState(false);

  const [movimentacoes, setMovimentacoes] = useState([]);
  const [loadingMovs, setLoadingMovs] = useState(false);
  const [tipoMov, setTipoMov] = useState("");
  const [movDataInicio, setMovDataInicio] = useState("");
  const [movDataFim, setMovDataFim] = useState("");

  const [lotesOciosos, setLotesOciosos] = useState([]);
  const [loadingOciosos, setLoadingOciosos] = useState(false);
  const [diasOciosos, setDiasOciosos] = useState(90);

  const [produtosOpcoes, setProdutosOpcoes] = useState([]);

  // Modais
  const [avulsaOpen, setAvulsaOpen] = useState(false);

  const [situacaoModal, setSituacaoModal] = useState({
    open: false,
    lote: null,
    situacao: "QUARENTENA",
    justificativa: "",
  });

  const [ajusteModal, setAjusteModal] = useState({
    open: false,
    lote: null,
    novoSaldo: "",
    novoConteudoAberto: "",
    novoConteudoPorUnidade: "",
    justificativa: "",
    observacao: "",
    errors: {},
  });

  const [baixaModal, setBaixaModal] = useState({
    open: false,
    lote: null,
    tipoBaixa: "DESCARTE",
    quantidade: "",
    justificativa: "",
    observacao: "",
    errors: {},
  });

  const [validadeModal, setValidadeModal] = useState({
    open: false,
    lote: null,
    novaDataValidade: "",
    justificativa: "",
    errors: {},
  });

  const [isSubmitting, setIsSubmitting] = useState(false);

  const carregarIndicadores = useCallback(async () => {
    setLoadingIndicadores(true);
    try {
      const data = await buscarIndicadoresEstoque();
      if (data) setIndicadores(data);
    } catch {
      // Mantém valores atuais
    } finally {
      setLoadingIndicadores(false);
    }
  }, []);

  const carregarLotes = useCallback(async () => {
    setLoadingLotes(true);
    try {
      const data = await listarLotesEstoque({
        termo,
        categoria,
        situacao: situacao || undefined,
        estoqueBaixo,
      });
      setLotes(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os lotes em estoque."));
    } finally {
      setLoadingLotes(false);
    }
  }, [termo, categoria, situacao, estoqueBaixo]);

  const carregarMovimentacoes = useCallback(async () => {
    setLoadingMovs(true);
    try {
      const data = await listarMovimentacoesEstoque({
        tipo: tipoMov || undefined,
        dataInicio: movDataInicio || undefined,
        dataFim: movDataFim || undefined,
      });
      setMovimentacoes(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar as movimentações."));
    } finally {
      setLoadingMovs(false);
    }
  }, [tipoMov, movDataInicio, movDataFim]);

  const carregarOciosos = useCallback(async () => {
    setLoadingOciosos(true);
    try {
      const data = await listarLotesOciosos(diasOciosos);
      setLotesOciosos(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os itens ociosos."));
    } finally {
      setLoadingOciosos(false);
    }
  }, [diasOciosos]);

  useEffect(() => {
    carregarIndicadores();
    listarOpcoesProdutos()
      .then((data) => setProdutosOpcoes(Array.isArray(data) ? data : []))
      .catch(() => setProdutosOpcoes([]));
  }, [carregarIndicadores]);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregarLotes();
    }, 220);
    return () => clearTimeout(timer);
  }, [carregarLotes]);

  useEffect(() => {
    if (abaAtiva === "movimentacoes") {
      carregarMovimentacoes();
    } else if (abaAtiva === "ociosos") {
      carregarOciosos();
    }
  }, [abaAtiva, carregarMovimentacoes, carregarOciosos]);

  const recarregarTudo = async () => {
    await Promise.all([
      carregarIndicadores(),
      carregarLotes(),
      abaAtiva === "movimentacoes" ? carregarMovimentacoes() : Promise.resolve(),
      abaAtiva === "ociosos" ? carregarOciosos() : Promise.resolve(),
    ]);
  };

  const categoriasDisponiveis = useMemo(() => {
    const set = new Set();
    lotes.forEach((l) => {
      if (l.categoria) set.add(l.categoria);
    });
    return Array.from(set).sort((a, b) => a.localeCompare(b, "pt-BR"));
  }, [lotes]);

  const handleSubmitSituacao = async (event) => {
    event.preventDefault();
    if (isSubmitting || !situacaoModal.lote) return;
    setIsSubmitting(true);
    try {
      await alterarSituacaoLote(situacaoModal.lote.loteId, {
        situacao: situacaoModal.situacao,
        justificativa: situacaoModal.justificativa.trim() || null,
      });
      toast.success("Situação do lote atualizada com sucesso.");
      setSituacaoModal({ open: false, lote: null, situacao: "QUARENTENA", justificativa: "" });
      await recarregarTudo();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível alterar a situação do lote."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSubmitAjuste = async (event) => {
    event.preventDefault();
    if (isSubmitting || !ajusteModal.lote) return;
    const errors = validateAjusteInventarioForm(
      ajusteModal,
      ajusteModal.lote.quantidadeAtual,
      ajusteModal.lote
    );
    if (Object.keys(errors).length > 0) {
      setAjusteModal((prev) => ({ ...prev, errors }));
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = {
        novoSaldo: Number(ajusteModal.novoSaldo),
        justificativa: ajusteModal.justificativa.trim(),
        observacao: ajusteModal.observacao.trim() || null,
      };
      if (ajusteModal.lote.fracionavel) {
        const abertoRaw = String(ajusteModal.novoConteudoAberto ?? "").trim();
        payload.novoConteudoAberto = abertoRaw === "" ? 0 : parseNumeroDecimal(abertoRaw);
        const capRaw = String(ajusteModal.novoConteudoPorUnidade ?? "").trim();
        if (capRaw !== "") {
          payload.novoConteudoPorUnidade = parseNumeroDecimal(capRaw);
        }
      }
      await ajustarInventarioLote(ajusteModal.lote.loteId, payload);
      toast.success("Ajuste de inventário registrado com sucesso.");
      setAjusteModal({
        open: false,
        lote: null,
        novoSaldo: "",
        novoConteudoAberto: "",
        novoConteudoPorUnidade: "",
        justificativa: "",
        observacao: "",
        errors: {},
      });
      await recarregarTudo();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível registrar o ajuste de inventário."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSubmitBaixa = async (event) => {
    event.preventDefault();
    if (isSubmitting || !baixaModal.lote) return;
    const saldoDisp = baixaModal.lote.fracionavel
      ? baixaModal.lote.saldoTotalConteudo
      : baixaModal.lote.quantidadeAtual;
    const errors = validateBaixaEspecialForm(
      baixaModal,
      saldoDisp,
      Boolean(baixaModal.lote.fracionavel)
    );
    if (Object.keys(errors).length > 0) {
      setBaixaModal((prev) => ({ ...prev, errors }));
      return;
    }

    setIsSubmitting(true);
    try {
      await registrarBaixaEspecialLote(baixaModal.lote.loteId, {
        tipoBaixa: baixaModal.tipoBaixa,
        quantidade: parseNumeroDecimal(baixaModal.quantidade),
        justificativa: baixaModal.justificativa.trim(),
        observacao: baixaModal.observacao.trim() || null,
      });
      toast.success("Baixa registrada com sucesso.");
      setBaixaModal({
        open: false,
        lote: null,
        tipoBaixa: "DESCARTE",
        quantidade: "",
        justificativa: "",
        observacao: "",
        errors: {},
      });
      await recarregarTudo();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível registrar a baixa do lote."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleSubmitValidade = async (event) => {
    event.preventDefault();
    if (isSubmitting || !validadeModal.lote) return;
    const errors = {};
    if (!validadeModal.novaDataValidade) {
      errors.novaDataValidade = "Informe a nova data de validade.";
    }
    if (!validadeModal.justificativa.trim()) {
      errors.justificativa = "Informe a justificativa da correção de validade.";
    }
    if (Object.keys(errors).length > 0) {
      setValidadeModal((prev) => ({ ...prev, errors }));
      return;
    }

    setIsSubmitting(true);
    try {
      await alterarValidadeLote(validadeModal.lote.loteId, {
        novaDataValidade: validadeModal.novaDataValidade,
        justificativa: validadeModal.justificativa.trim(),
      });
      toast.success("Data de validade atualizada com sucesso.");
      setValidadeModal({
        open: false,
        lote: null,
        novaDataValidade: "",
        justificativa: "",
        errors: {},
      });
      await recarregarTudo();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível alterar a validade do lote."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const abrirValidadeModal = (lote) => {
    setValidadeModal({
      open: true,
      lote,
      novaDataValidade: lote.dataValidade || "",
      justificativa: "",
      errors: {},
    });
  };

  const abrirSituacaoModal = (lote) => {
    const proxima = lote.situacao === "DISPONIVEL" ? "QUARENTENA" : "DISPONIVEL";
    setSituacaoModal({
      open: true,
      lote,
      situacao: proxima,
      justificativa: "",
    });
  };

  const abrirAjusteModal = (lote) => {
    setAjusteModal({
      open: true,
      lote,
      novoSaldo: String(lote.quantidadeAtual),
      novoConteudoAberto: lote.fracionavel
        ? String(Number(lote.conteudoAbertoAtual ?? 0))
        : "",
      novoConteudoPorUnidade: lote.fracionavel && lote.conteudoPorUnidade
        ? String(lote.conteudoPorUnidade)
        : "",
      justificativa: "",
      observacao: "",
      errors: {},
    });
  };

  const abrirBaixaModal = (lote) => {
    const saldoInicial = lote.fracionavel
      ? Number(lote.saldoTotalConteudo ?? 0)
      : Number(lote.quantidadeAtual ?? 0);
    setBaixaModal({
      open: true,
      lote,
      tipoBaixa: lote.situacao === "VENCIDO" ? "DESCARTE" : "DOACAO",
      quantidade: String(saldoInicial),
      justificativa: "",
      observacao: "",
      errors: {},
    });
  };

  const colunasLotes = [
    {
      key: "produto",
      label: "Produto / Registro",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
            {row.produtoNome}
          </div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)", marginTop: 2 }}>
            {row.produtoCodigo} · {row.categoria} · {row.unidadeMedida}
            {row.documentoRegistro ? ` · Reg.: ${row.documentoRegistro}` : ""}
            {row.controleEspecial ? " · Controle especial" : ""}
          </div>
        </div>
      ),
    },
    {
      key: "lote",
      label: "Lote / Fabricante / Fornecedor",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 600 }}>
            {row.numeroLote} · {row.fabricante}
          </div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            {row.fornecedorNome
              ? `${row.fornecedorNome}${row.numeroNotaFiscal ? ` (NF ${row.numeroNotaFiscal})` : ""}`
              : "Entrada avulsa"}
          </div>
        </div>
      ),
    },
    {
      key: "dataValidade",
      label: "Validade",
      render: (row) => (
        <div>
          <div>{formatDateBr(row.dataValidade)}</div>
          {row.localizacaoArmazenamento && (
            <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
              {row.localizacaoArmazenamento}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "quantidadeAtual",
      label: "Saldo / Valores",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 700 }}>
            {row.quantidadeAtual} / {row.quantidadeInicial} {row.unidadeMedida}
            {row.fracionavel && row.conteudoPorUnidade
              ? ` (${formatQtd(row.conteudoPorUnidade)} ${row.unidadeConteudo || "mL"}/${row.unidadeMedida})`
              : ""}
          </div>
          {row.fracionavel && (
            <div style={{ fontSize: 12, color: "var(--sfar-primary)", fontWeight: 600 }}>
              Total: {formatQtd(row.saldoTotalConteudo)} {row.unidadeConteudo || "mL"}
              {Number(row.conteudoAbertoAtual) > 0
                ? ` · Frasco aberto: ${formatQtd(row.conteudoAbertoAtual)} ${row.unidadeConteudo || "mL"}`
                : ""}
            </div>
          )}
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            Unit.: {formatCurrencyBRL(row.valorUnitarioCompra)} · Total:{" "}
            {formatCurrencyBRL(row.valorTotalAtual)}
          </div>
        </div>
      ),
    },
    {
      key: "situacao",
      label: "Situação",
      render: (row) => {
        const meta = SITUACAO_LOTE_META[row.situacao] || {
          label: row.situacao,
          tone: "neutral",
          icon: "circleInfo",
        };
        return (
          <div style={{ display: "flex", flexDirection: "column", gap: 6, alignItems: "flex-start" }}>
            <StatusBadge tone={meta.tone} icon={meta.icon}>
              {meta.label}
            </StatusBadge>
            {row.abaixoDoMinimo && (
              <StatusBadge tone="warning" icon="warning">
                Abaixo do mínimo ({row.saldoDisponivelProduto}/{row.estoqueMinimo})
              </StatusBadge>
            )}
          </div>
        );
      },
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) => (
        <div className={ui.actionsCell}>
          {(row.situacao === "DISPONIVEL" || row.situacao === "QUARENTENA") && (
            <button
              type="button"
              className={ui.iconBtn}
              title={row.situacao === "DISPONIVEL" ? "Colocar em quarentena" : "Liberar lote"}
              aria-label="Alterar situação do lote"
              onClick={() => abrirSituacaoModal(row)}
            >
              <SfarIcon name={row.situacao === "DISPONIVEL" ? "lock" : "circleCheck"} size={14} />
            </button>
          )}
          <button
            type="button"
            className={ui.iconBtn}
            title="Corrigir data de validade"
            aria-label="Corrigir data de validade"
            onClick={() => abrirValidadeModal(row)}
          >
            <SfarIcon name="calendarCheck" size={14} />
          </button>
          <button
            type="button"
            className={ui.iconBtn}
            title="Ajustar inventário"
            aria-label="Ajustar inventário"
            onClick={() => abrirAjusteModal(row)}
          >
            <SfarIcon name="edit" size={14} />
          </button>
          {(row.quantidadeAtual > 0 || Number(row.conteudoAbertoAtual) > 0) && (
            <button
              type="button"
              className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
              title="Registrar baixa (descarte, doação ou permuta)"
              aria-label="Registrar baixa especial"
              onClick={() => abrirBaixaModal(row)}
            >
              <SfarIcon name="trash" size={14} />
            </button>
          )}
        </div>
      ),
    },
  ];

  const colunasMovimentacoes = [
    {
      key: "dataHora",
      label: "Data / Hora",
      render: (row) => formatDateTimeBr(row.dataHora),
    },
    {
      key: "tipoMovimentacao",
      label: "Tipo",
      render: (row) => {
        const meta = TIPO_MOVIMENTACAO_META[row.tipoMovimentacao] || {
          label: row.tipoMovimentacao,
          tone: "neutral",
        };
        return <StatusBadge tone={meta.tone}>{meta.label}</StatusBadge>;
      },
    },
    {
      key: "produto",
      label: "Produto / Lote",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 600 }}>{row.produtoNome}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            {row.produtoCodigo} · Lote {row.numeroLote}
          </div>
        </div>
      ),
    },
    {
      key: "quantidade",
      label: "Movimento",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 700 }}>
            {formatQtd(row.quantidade)} {row.unidadeMedida}
          </div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            Saldo: {formatQtd(row.saldoAnterior)} → {formatQtd(row.saldoPosterior)} {row.unidadeMedida}
          </div>
        </div>
      ),
    },
    {
      key: "motivo",
      label: "Motivo / Responsável",
      render: (row) => (
        <div>
          <div>{row.motivo}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
            {row.usuarioNome}
            {row.observacao ? ` · ${row.observacao}` : ""}
          </div>
        </div>
      ),
    },
  ];

  const colunasOciosos = [
    ...colunasLotes.slice(0, 4),
    {
      key: "ultimaMovimentacaoEm",
      label: "Última Movimentação",
      render: (row) => formatDateTimeBr(row.ultimaMovimentacaoEm),
    },
    {
      key: "acaoOcioso",
      label: "Destinação",
      align: "right",
      render: (row) => (
        <div className={ui.actionsCell}>
          <SfarButton
            size="sm"
            variant="secondary"
            icon="boxOpen"
            onClick={() => abrirBaixaModal(row)}
          >
            Doar / Permutar / Descartar
          </SfarButton>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="boxes"
        title="Análise e Gestão de Estoque"
        subtitle="Monitore lotes, validades, estoque mínimo, ajustes de inventário e trilha de movimentações"
        actions={
          <>
            <SfarButton
              variant="secondary"
              icon="fileInvoice"
              onClick={() => router.push("/sfar/farmaceutico/notas-entrada")}
            >
              Notas de Entrada
            </SfarButton>
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => setAvulsaOpen(true)}
            >
              Entrada Avulsa
            </SfarButton>
          </>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Produtos no total"
          value={loadingIndicadores ? "..." : indicadores.totalProdutosComLote}
          hint={`${indicadores.totalLotesAtivos} lotes com saldo`}
          icon="boxes"
          tone="primary"
          onClick={() => {
            setAbaAtiva("lotes");
            setSituacao("");
            setEstoqueBaixo(false);
          }}
        />
        <KpiCard
          label="Validade vencida"
          value={loadingIndicadores ? "..." : indicadores.lotesVencidos}
          hint="Lotes expirados para segregação/descarte"
          icon="calendarXmark"
          tone="danger"
          onClick={() => {
            setAbaAtiva("lotes");
            setSituacao("VENCIDO");
            setEstoqueBaixo(false);
          }}
        />
        <KpiCard
          label={`Vencendo em até ${indicadores.diasAlertaVencimento ?? 60} dias`}
          value={loadingIndicadores ? "..." : indicadores.lotesVencendo60Dias}
          hint="Prioridade na dispensação por validade"
          icon="clock"
          tone="warning"
          onClick={() => {
            setAbaAtiva("lotes");
            setSituacao("DISPONIVEL");
            setEstoqueBaixo(false);
          }}
        />
        <KpiCard
          label="Abaixo do estoque mínimo"
          value={loadingIndicadores ? "..." : indicadores.produtosAbaixoMinimo}
          hint="Produtos que exigem reposição"
          icon="warning"
          tone="purple"
          onClick={() => {
            setAbaAtiva("lotes");
            setSituacao("");
            setEstoqueBaixo(true);
          }}
        />
      </div>

      {/* Abas */}
      <div
        role="tablist"
        aria-label="Seções de gestão de estoque"
        style={{
          display: "flex",
          gap: 8,
          flexWrap: "wrap",
          marginBottom: 18,
          borderBottom: "1px solid var(--sfar-border)",
          paddingBottom: 12,
        }}
      >
        {TABS.map((tab) => {
          const ativa = abaAtiva === tab.key;
          return (
            <SfarButton
              key={tab.key}
              variant={ativa ? "primary" : "ghost"}
              size="sm"
              icon={tab.icon}
              role="tab"
              aria-selected={ativa}
              onClick={() => setAbaAtiva(tab.key)}
            >
              {tab.label}
              {tab.key === "ociosos" && indicadores.lotesOciosos > 0
                ? ` (${indicadores.lotesOciosos})`
                : ""}
            </SfarButton>
          );
        })}
      </div>

      {abaAtiva === "lotes" && (
        <>
          <FilterBar>
            <div className={ui.searchInputWrap}>
              <SfarIcon name="search" size={14} className={ui.searchIcon} />
              <input
                type="text"
                className={ui.searchInput}
                placeholder="Buscar por produto, código, lote ou fabricante..."
                value={termo}
                onChange={(e) => setTermo(e.target.value)}
              />
            </div>

            <select
              className={ui.selectInput}
              aria-label="Filtrar por categoria"
              value={categoria}
              onChange={(e) => setCategoria(e.target.value)}
            >
              <option value="">Todas as categorias</option>
              {categoriasDisponiveis.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>

            <select
              className={ui.selectInput}
              aria-label="Filtrar por situação"
              value={situacao}
              onChange={(e) => setSituacao(e.target.value)}
            >
              <option value="">Todas as situações</option>
              <option value="DISPONIVEL">Disponível</option>
              <option value="QUARENTENA">Quarentena</option>
              <option value="VENCIDO">Vencido</option>
              <option value="ESGOTADO">Esgotado</option>
            </select>

            <label className={ui.checkboxRow} style={{ padding: "8px 12px" }}>
              <input
                type="checkbox"
                checked={estoqueBaixo}
                onChange={(e) => setEstoqueBaixo(e.target.checked)}
              />
              <span>Abaixo do mínimo</span>
            </label>
          </FilterBar>

          <DataTable
            columns={colunasLotes}
            data={lotes}
            rowKey={(row) => row.loteId}
            emptyIcon="boxes"
            emptyTitle={loadingLotes ? "Carregando lotes..." : "Nenhum lote encontrado"}
            emptyDescription="Ajuste os filtros ou registre uma nota fiscal de entrada para incluir lotes no estoque."
            footerText={`${lotes.length} lote(s) exibido(s)`}
          />
        </>
      )}

      {abaAtiva === "movimentacoes" && (
        <>
          <FilterBar>
            <select
              className={ui.selectInput}
              aria-label="Filtrar por tipo de movimentação"
              value={tipoMov}
              onChange={(e) => setTipoMov(e.target.value)}
            >
              <option value="">Todos os tipos</option>
              {Object.entries(TIPO_MOVIMENTACAO_META).map(([key, meta]) => (
                <option key={key} value={key}>
                  {meta.label}
                </option>
              ))}
            </select>

            <input
              type="date"
              className={ui.selectInput}
              aria-label="Data inicial"
              value={movDataInicio}
              onChange={(e) => setMovDataInicio(e.target.value)}
            />
            <input
              type="date"
              className={ui.selectInput}
              aria-label="Data final"
              value={movDataFim}
              onChange={(e) => setMovDataFim(e.target.value)}
            />

            {(tipoMov || movDataInicio || movDataFim) && (
              <SfarButton
                variant="ghost"
                size="sm"
                icon="close"
                onClick={() => {
                  setTipoMov("");
                  setMovDataInicio("");
                  setMovDataFim("");
                }}
              >
                Limpar filtros
              </SfarButton>
            )}
          </FilterBar>

          <DataTable
            columns={colunasMovimentacoes}
            data={movimentacoes}
            rowKey={(row) => row.id}
            emptyIcon="clockRotateLeft"
            emptyTitle={loadingMovs ? "Carregando movimentações..." : "Nenhuma movimentação registrada"}
            emptyDescription="Todas as entradas, ajustes e baixas ficam registradas nesta trilha de auditoria."
            footerText={`${movimentacoes.length} movimentação(ões) listada(s)`}
          />
        </>
      )}

      {abaAtiva === "ociosos" && (
        <>
          <FilterBar>
            <span style={{ fontSize: 14, color: "var(--sfar-text-secondary)" }}>
              Lotes disponíveis sem movimentação há pelo menos:
            </span>
            <select
              className={ui.selectInput}
              aria-label="Período de inatividade"
              value={diasOciosos}
              onChange={(e) => setDiasOciosos(Number(e.target.value))}
            >
              <option value={60}>60 dias</option>
              <option value={90}>90 dias</option>
              <option value={120}>120 dias</option>
              <option value={180}>180 dias</option>
            </select>
          </FilterBar>

          <DataTable
            columns={colunasOciosos}
            data={lotesOciosos}
            rowKey={(row) => row.loteId}
            emptyIcon="boxOpen"
            emptyTitle={
              loadingOciosos
                ? "Verificando itens ociosos..."
                : "Nenhum lote ocioso neste período"
            }
            emptyDescription="Lotes sem movimentação prolongada aparecem aqui para avaliação de doação, permuta ou descarte."
            footerText={`${lotesOciosos.length} lote(s) ocioso(s) encontrado(s)`}
          />
        </>
      )}

      <EntradaAvulsaModal
        open={avulsaOpen}
        produtosPrecarregados={produtosOpcoes}
        onClose={() => setAvulsaOpen(false)}
        onSaved={recarregarTudo}
      />

      {/* Modal Alterar Situação */}
      {situacaoModal.open && situacaoModal.lote && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="lock" size={18} />
                <h2 className={ui.modalTitle}>Alterar Situação do Lote</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() =>
                  setSituacaoModal({ open: false, lote: null, situacao: "QUARENTENA", justificativa: "" })
                }
                disabled={isSubmitting}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleSubmitSituacao}>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  <strong>{situacaoModal.lote.produtoNome}</strong> — Lote{" "}
                  <strong>{situacaoModal.lote.numeroLote}</strong>
                </p>
                <div className={ui.formGroup} style={{ marginBottom: 14 }}>
                  <label className={ui.formLabel}>Nova Situação</label>
                  <select
                    className={ui.formControl}
                    value={situacaoModal.situacao}
                    onChange={(e) =>
                      setSituacaoModal((prev) => ({ ...prev, situacao: e.target.value }))
                    }
                  >
                    <option value="DISPONIVEL">Disponível</option>
                    <option value="QUARENTENA">Quarentena</option>
                  </select>
                </div>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel}>Justificativa</label>
                  <textarea
                    className={`${ui.formControl} ${ui.formTextarea}`}
                    value={situacaoModal.justificativa}
                    onChange={(e) =>
                      setSituacaoModal((prev) => ({ ...prev, justificativa: e.target.value }))
                    }
                    placeholder="Informe o motivo da alteração de situação..."
                  />
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  onClick={() =>
                    setSituacaoModal({ open: false, lote: null, situacao: "QUARENTENA", justificativa: "" })
                  }
                  disabled={isSubmitting}
                >
                  Cancelar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Salvando..." : "Confirmar"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Ajuste de Inventário */}
      {ajusteModal.open && ajusteModal.lote && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="edit" size={18} />
                <h2 className={ui.modalTitle}>Ajuste de Inventário</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() =>
                  setAjusteModal({
                    open: false,
                    lote: null,
                    novoSaldo: "",
                    justificativa: "",
                    observacao: "",
                    errors: {},
                  })
                }
                disabled={isSubmitting}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleSubmitAjuste}>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  <strong>{ajusteModal.lote.produtoNome}</strong> — Lote{" "}
                  <strong>{ajusteModal.lote.numeroLote}</strong> (Saldo atual:{" "}
                  <strong>
                    {ajusteModal.lote.fracionavel
                      ? `${formatQtd(ajusteModal.lote.saldoTotalConteudo)} ${ajusteModal.lote.unidadeConteudo || "mL"} (${ajusteModal.lote.quantidadeAtual} fechado(s) + ${formatQtd(ajusteModal.lote.conteudoAbertoAtual)} ${ajusteModal.lote.unidadeConteudo || "mL"} aberto)`
                      : `${ajusteModal.lote.quantidadeAtual} ${ajusteModal.lote.unidadeMedida}`}
                  </strong>)
                </p>
                <div className={ui.formGroup} style={{ marginBottom: 14 }}>
                  <label className={ui.formLabel}>
                    {ajusteModal.lote.fracionavel
                      ? `Frascos/Unidades Fechados (${ajusteModal.lote.unidadeMedida})`
                      : "Novo Saldo Contado"}{" "}
                    <span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    type="number"
                    min="0"
                    step="1"
                    className={`${ui.formControl} ${
                      ajusteModal.errors.novoSaldo ? ui.formControlError : ""
                    }`}
                    value={ajusteModal.novoSaldo}
                    onChange={(e) =>
                      setAjusteModal((prev) => ({
                        ...prev,
                        novoSaldo: e.target.value,
                        errors: { ...prev.errors, novoSaldo: undefined },
                      }))
                    }
                  />
                  {ajusteModal.errors.novoSaldo && (
                    <span className={ui.formErrorText}>{ajusteModal.errors.novoSaldo}</span>
                  )}
                </div>

                {ajusteModal.lote.fracionavel && (
                  <div className={ui.formGrid} style={{ marginBottom: 14 }}>
                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Saldo no frasco aberto ({ajusteModal.lote.unidadeConteudo || "mL"})
                      </label>
                      <input
                        type="text"
                        inputMode="decimal"
                        className={`${ui.formControl} ${
                          ajusteModal.errors.novoConteudoAberto ? ui.formControlError : ""
                        }`}
                        value={ajusteModal.novoConteudoAberto}
                        onChange={(e) =>
                          setAjusteModal((prev) => ({
                            ...prev,
                            novoConteudoAberto: e.target.value,
                            errors: { ...prev.errors, novoConteudoAberto: undefined },
                          }))
                        }
                        placeholder="0"
                      />
                      {ajusteModal.errors.novoConteudoAberto && (
                        <span className={ui.formErrorText}>
                          {ajusteModal.errors.novoConteudoAberto}
                        </span>
                      )}
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Conteúdo por {ajusteModal.lote.unidadeMedida} (
                        {ajusteModal.lote.unidadeConteudo || "mL"})
                      </label>
                      <input
                        type="text"
                        inputMode="decimal"
                        className={`${ui.formControl} ${
                          ajusteModal.errors.novoConteudoPorUnidade ? ui.formControlError : ""
                        }`}
                        value={ajusteModal.novoConteudoPorUnidade}
                        onChange={(e) =>
                          setAjusteModal((prev) => ({
                            ...prev,
                            novoConteudoPorUnidade: e.target.value,
                            errors: { ...prev.errors, novoConteudoPorUnidade: undefined },
                          }))
                        }
                      />
                      {ajusteModal.errors.novoConteudoPorUnidade && (
                        <span className={ui.formErrorText}>
                          {ajusteModal.errors.novoConteudoPorUnidade}
                        </span>
                      )}
                    </div>
                  </div>
                )}

                <div className={ui.formGroup} style={{ marginBottom: 14 }}>
                  <label className={ui.formLabel}>
                    Justificativa <span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    type="text"
                    className={`${ui.formControl} ${
                      ajusteModal.errors.justificativa ? ui.formControlError : ""
                    }`}
                    value={ajusteModal.justificativa}
                    onChange={(e) =>
                      setAjusteModal((prev) => ({ ...prev, justificativa: e.target.value }))
                    }
                    placeholder="Ex.: Inventário periódico mensal"
                  />
                  {ajusteModal.errors.justificativa && (
                    <span className={ui.formErrorText}>{ajusteModal.errors.justificativa}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel}>Observação</label>
                  <textarea
                    className={`${ui.formControl} ${ui.formTextarea}`}
                    value={ajusteModal.observacao}
                    onChange={(e) =>
                      setAjusteModal((prev) => ({ ...prev, observacao: e.target.value }))
                    }
                  />
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  onClick={() =>
                    setAjusteModal({
                      open: false,
                      lote: null,
                      novoSaldo: "",
                      justificativa: "",
                      observacao: "",
                      errors: {},
                    })
                  }
                  disabled={isSubmitting}
                >
                  Cancelar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Registrando..." : "Salvar Ajuste"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Alterar Validade */}
      {validadeModal.open && validadeModal.lote && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="calendarCheck" size={18} />
                <h2 className={ui.modalTitle}>Alterar Data de Validade do Lote</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() =>
                  setValidadeModal({
                    open: false,
                    lote: null,
                    novaDataValidade: "",
                    justificativa: "",
                    errors: {},
                  })
                }
                disabled={isSubmitting}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleSubmitValidade} noValidate>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  <strong>{validadeModal.lote.produtoNome}</strong> — Lote{" "}
                  <strong>{validadeModal.lote.numeroLote}</strong> (Validade atual:{" "}
                  <strong>{formatDateBr(validadeModal.lote.dataValidade)}</strong>)
                </p>
                <div className={ui.formGroup} style={{ marginBottom: 14 }}>
                  <label className={ui.formLabel}>
                    Nova Data de Validade <span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    type="date"
                    className={`${ui.formControl} ${
                      validadeModal.errors.novaDataValidade ? ui.formControlError : ""
                    }`}
                    value={validadeModal.novaDataValidade}
                    onChange={(e) =>
                      setValidadeModal((prev) => ({
                        ...prev,
                        novaDataValidade: e.target.value,
                        errors: { ...prev.errors, novaDataValidade: undefined },
                      }))
                    }
                  />
                  {validadeModal.errors.novaDataValidade && (
                    <span className={ui.formErrorText}>
                      {validadeModal.errors.novaDataValidade}
                    </span>
                  )}
                </div>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel}>
                    Justificativa da Correção <span className={ui.requiredMark}>*</span>
                  </label>
                  <textarea
                    className={`${ui.formControl} ${ui.formTextarea} ${
                      validadeModal.errors.justificativa ? ui.formControlError : ""
                    }`}
                    value={validadeModal.justificativa}
                    onChange={(e) =>
                      setValidadeModal((prev) => ({
                        ...prev,
                        justificativa: e.target.value,
                        errors: { ...prev.errors, justificativa: undefined },
                      }))
                    }
                    placeholder="Ex.: Erro de digitação no lançamento da nota fiscal (validade impressa na embalagem)"
                  />
                  {validadeModal.errors.justificativa && (
                    <span className={ui.formErrorText}>{validadeModal.errors.justificativa}</span>
                  )}
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  onClick={() =>
                    setValidadeModal({
                      open: false,
                      lote: null,
                      novaDataValidade: "",
                      justificativa: "",
                      errors: {},
                    })
                  }
                  disabled={isSubmitting}
                >
                  Cancelar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Salvando..." : "Salvar Nova Validade"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Baixa Especial */}
      {baixaModal.open && baixaModal.lote && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="trash" size={18} />
                <h2 className={ui.modalTitle}>Registrar Baixa de Lote</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() =>
                  setBaixaModal({
                    open: false,
                    lote: null,
                    tipoBaixa: "DESCARTE",
                    quantidade: "",
                    justificativa: "",
                    observacao: "",
                    errors: {},
                  })
                }
                disabled={isSubmitting}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleSubmitBaixa}>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  <strong>{baixaModal.lote.produtoNome}</strong> — Lote{" "}
                  <strong>{baixaModal.lote.numeroLote}</strong> (Saldo disponível:{" "}
                  <strong>
                    {baixaModal.lote.fracionavel
                      ? `${formatQtd(baixaModal.lote.saldoTotalConteudo)} ${baixaModal.lote.unidadeConteudo || "mL"}`
                      : `${baixaModal.lote.quantidadeAtual} ${baixaModal.lote.unidadeMedida}`}
                  </strong>)
                </p>

                <div className={ui.formGrid}>
                  <div className={ui.formGroup}>
                    <label className={ui.formLabel}>
                      Tipo de Baixa <span className={ui.requiredMark}>*</span>
                    </label>
                    <select
                      className={ui.formControl}
                      value={baixaModal.tipoBaixa}
                      onChange={(e) =>
                        setBaixaModal((prev) => ({ ...prev, tipoBaixa: e.target.value }))
                      }
                    >
                      <option value="DESCARTE">Descarte (vencimento/avaria)</option>
                      <option value="DOACAO">Doação institucional</option>
                      <option value="PERMUTA">Permuta entre unidades</option>
                    </select>
                  </div>

                  <div className={ui.formGroup}>
                    <label className={ui.formLabel}>
                      Quantidade ({baixaModal.lote.fracionavel ? baixaModal.lote.unidadeConteudo || "mL" : baixaModal.lote.unidadeMedida}){" "}
                      <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="number"
                      min={baixaModal.lote.fracionavel ? "0.001" : "1"}
                      max={
                        baixaModal.lote.fracionavel
                          ? baixaModal.lote.saldoTotalConteudo
                          : baixaModal.lote.quantidadeAtual
                      }
                      step={baixaModal.lote.fracionavel ? "any" : "1"}
                      className={`${ui.formControl} ${
                        baixaModal.errors.quantidade ? ui.formControlError : ""
                      }`}
                      value={baixaModal.quantidade}
                      onChange={(e) =>
                        setBaixaModal((prev) => ({ ...prev, quantidade: e.target.value }))
                      }
                    />
                    {baixaModal.errors.quantidade && (
                      <span className={ui.formErrorText}>{baixaModal.errors.quantidade}</span>
                    )}
                  </div>

                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>
                      Justificativa <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="text"
                      className={`${ui.formControl} ${
                        baixaModal.errors.justificativa ? ui.formControlError : ""
                      }`}
                      value={baixaModal.justificativa}
                      onChange={(e) =>
                        setBaixaModal((prev) => ({ ...prev, justificativa: e.target.value }))
                      }
                      placeholder="Ex.: Lote vencido encaminhado para descarte ou termo de doação"
                    />
                    {baixaModal.errors.justificativa && (
                      <span className={ui.formErrorText}>{baixaModal.errors.justificativa}</span>
                    )}
                  </div>

                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>Observações / Documento</label>
                    <textarea
                      className={`${ui.formControl} ${ui.formTextarea}`}
                      value={baixaModal.observacao}
                      onChange={(e) =>
                        setBaixaModal((prev) => ({ ...prev, observacao: e.target.value }))
                      }
                    />
                  </div>
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  onClick={() =>
                    setBaixaModal({
                      open: false,
                      lote: null,
                      tipoBaixa: "DESCARTE",
                      quantidade: "",
                      justificativa: "",
                      observacao: "",
                      errors: {},
                    })
                  }
                  disabled={isSubmitting}
                >
                  Cancelar
                </SfarButton>
                <SfarButton
                  type="submit"
                  variant={baixaModal.tipoBaixa === "DESCARTE" ? "dangerSolid" : "primary"}
                  icon="check"
                  disabled={isSubmitting}
                >
                  {isSubmitting ? "Registrando..." : "Confirmar Baixa"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}

export default AnaliseEstoqueManager;
