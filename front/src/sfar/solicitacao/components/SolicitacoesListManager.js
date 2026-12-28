import React, { useCallback, useEffect, useState } from "react";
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
import {
  listarMinhasSolicitacoes,
  listarTodasSolicitacoes,
  listarMedicosSfar,
  listarSetoresSfar,
  buscarIndicadoresSolicitacoes,
  buscarDetalheSolicitacaoFarmaceutico,
  buscarDetalheSolicitacaoMedico,
} from "../services/solicitacaoService";
import { gerarSolicitacaoPdf } from "../utils/kitDocumentosPdf";
import {
  mergeSetoresSugestoes,
  STATUS_SOLICITACAO_META,
  CATEGORIA_SOLICITACAO_META,
  formatDateTimeBr,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";

const ABAS_CATEGORIA = [
  { key: "", label: "Todas", icon: "clipboardList" },
  { key: "GERAL", label: "Geral", icon: "clipboardList" },
  { key: "MEDICAMENTOS_CONTROLADOS", label: "Controlados", icon: "shield" },
  { key: "KIT_CIRURGICO", label: "Kits Cirúrgicos", icon: "kitMedical" },
  { key: "CONTINGENCIA", label: "Contingência", icon: "warning" },
  { key: "DEVOLUCOES", label: "Devoluções", icon: "rotateLeft" },
];

function SolicitacoesListManager({ role = "medico" }) {
  const router = useRouter();
  const isFarmaceutico = role === "farmaceutico";

  const [solicitacoes, setSolicitacoes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [medicos, setMedicos] = useState([]);
  const [setoresSugestoes, setSetoresSugestoes] = useState(() => mergeSetoresSugestoes([]));
  const [indicadores, setIndicadores] = useState({
    abertas: 0,
    emAnalise: 0,
    disponiveisRetirada: 0,
    atendidasParcialmente: 0,
    concluidas: 0,
    comAlertaReserva: 0,
    kitsAguardandoDevolucao: 0,
    contingenciasPendentes: 0,
  });

  const [termo, setTermo] = useState("");
  const [categoria, setCategoria] = useState("");
  const [status, setStatus] = useState("");
  const [setor, setSetor] = useState("");
  const [medicoId, setMedicoId] = useState("");
  const [dataInicio, setDataInicio] = useState("");
  const [dataFim, setDataFim] = useState("");
  const [dateResetKey, setDateResetKey] = useState(0);
  const [downloadingPdfId, setDownloadingPdfId] = useState(null);

  const periodoInvalido = Boolean(dataInicio && dataFim && dataInicio > dataFim);

  useEffect(() => {
    listarSetoresSfar()
      .then((lista) => setSetoresSugestoes(mergeSetoresSugestoes(lista)))
      .catch(() => {});
    if (!isFarmaceutico) return;
    Promise.all([
      listarMedicosSfar().catch(() => []),
      buscarIndicadoresSolicitacoes().catch(() => null),
    ]).then(([meds, inds]) => {
      setMedicos(Array.isArray(meds) ? meds : []);
      if (inds) setIndicadores(inds);
    });
  }, [isFarmaceutico]);

  const carregar = useCallback(async () => {
    if (dataInicio && dataFim && dataInicio > dataFim) {
      return;
    }
    setLoading(true);
    try {
      const isAbaContingencia = categoria === "CONTINGENCIA";
      const isAbaDevolucoes = categoria === "DEVOLUCOES";
      const filtros = {
        termo,
        categoria: !isAbaContingencia && !isAbaDevolucoes && categoria ? categoria : undefined,
        status: status || undefined,
        setor: setor || undefined,
        dataInicio: dataInicio || undefined,
        dataFim: dataFim || undefined,
        somenteContingencia: isAbaContingencia || undefined,
        somenteDevolucoes: isAbaDevolucoes || undefined,
      };
      const data = isFarmaceutico
        ? await listarTodasSolicitacoes({ ...filtros, medicoId: medicoId || undefined })
        : await listarMinhasSolicitacoes(filtros);
      setSolicitacoes(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar as solicitações.")
      );
    } finally {
      setLoading(false);
    }
  }, [isFarmaceutico, termo, categoria, status, setor, medicoId, dataInicio, dataFim]);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregar();
    }, 220);
    return () => clearTimeout(timer);
  }, [carregar]);

  const abrirDetalhe = (id) => {
    router.push(
      isFarmaceutico
        ? `/sfar/farmaceutico/solicitacoes/${id}`
        : `/sfar/medico/solicitacoes/${id}`
    );
  };

  const handleBaixarPdfRapido = async (row, incluirHistorico = false) => {
    if (downloadingPdfId) return;
    setDownloadingPdfId(row.id);
    try {
      const detalhe = isFarmaceutico
        ? await buscarDetalheSolicitacaoFarmaceutico(row.id)
        : await buscarDetalheSolicitacaoMedico(row.id);
      gerarSolicitacaoPdf(detalhe, { incluirHistorico });
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível gerar o PDF da solicitação.")
      );
    } finally {
      setDownloadingPdfId(null);
    }
  };

  const columns = [
    {
      key: "numeroProtocolo",
      label: "Protocolo",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 700, color: "var(--sfar-text-primary)" }}>
            {row.numeroProtocolo}
          </div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-muted)", marginTop: 2 }}>
            {formatDateTimeBr(row.dataCriacao)}
          </div>
        </div>
      ),
    },
    ...(isFarmaceutico
      ? [
          {
            key: "medicoNome",
            label: "Médico Solicitante",
            render: (row) => (
              <div>
                <div style={{ fontWeight: 600 }}>{row.medicoNome}</div>
                {row.medicoCrmv && (
                  <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                    CRMV {row.medicoCrmv}
                  </div>
                )}
              </div>
            ),
          },
        ]
      : []),
    {
      key: "categoria",
      label: "Categoria / Paciente",
      render: (row) => {
        const catMeta = CATEGORIA_SOLICITACAO_META[row.categoria] || {
          label: row.categoria,
          tone: "neutral",
          icon: "clipboardList",
        };
        return (
          <div style={{ display: "flex", flexDirection: "column", gap: 4, alignItems: "flex-start" }}>
            <StatusBadge tone={catMeta.tone} icon={catMeta.icon}>
              {catMeta.label}
            </StatusBadge>
            <span style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
              {row.setor ? `Setor: ${row.setor} · ` : ""}
              {row.animalNome
                ? `${row.animalNome}${row.animalProntuario ? ` (${row.animalProntuario})` : ""}`
                : "Sem paciente vinculado"}
              {" · "}
              {row.quantidadeItens} {row.quantidadeItens === 1 ? "item" : "itens"}
            </span>
          </div>
        );
      },
    },
    {
      key: "status",
      label: "Status",
      render: (row) => {
        const meta = STATUS_SOLICITACAO_META[row.status] || {
          label: row.status,
          tone: "neutral",
          icon: "circleInfo",
        };
        return (
          <div style={{ display: "flex", flexDirection: "column", gap: 4, alignItems: "flex-start" }}>
            <StatusBadge tone={meta.tone} icon={meta.icon}>
              {meta.label}
            </StatusBadge>
            {isFarmaceutico && row.alertaReservaPessoal && (
              <StatusBadge tone="warning" icon="warning">
                Acima da média histórica
              </StatusBadge>
            )}
            {row.foraExpediente && (
              <span style={{ fontSize: 11, color: "var(--sfar-text-muted)" }}>
                Aberta fora do expediente
              </span>
            )}
          </div>
        );
      },
    },
    {
      key: "dataLimiteRetirada",
      label: "Prazo de Retirada",
      render: (row) =>
        row.dataLimiteRetirada ? (
          <div>
            <div>{formatDateTimeBr(row.dataLimiteRetirada)}</div>
            {row.entregueEm && (
              <div style={{ fontSize: 12, color: "var(--sfar-success-text)" }}>
                Entregue em {formatDateTimeBr(row.entregueEm)}
              </div>
            )}
          </div>
        ) : (
          <span style={{ color: "var(--sfar-text-muted)" }}>—</span>
        ),
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) => (
        <div className={ui.actionsCell}>
          <button
            type="button"
            className={ui.iconBtn}
            title="Baixar PDF (Sem Histórico)"
            aria-label={`Baixar PDF sem histórico da solicitação ${row.numeroProtocolo}`}
            disabled={downloadingPdfId === row.id}
            onClick={() => handleBaixarPdfRapido(row, false)}
          >
            <SfarIcon name="filePdf" size={14} />
          </button>
          <button
            type="button"
            className={ui.iconBtn}
            title="Baixar PDF (Com Histórico)"
            aria-label={`Baixar PDF com histórico da solicitação ${row.numeroProtocolo}`}
            disabled={downloadingPdfId === row.id}
            onClick={() => handleBaixarPdfRapido(row, true)}
          >
            <SfarIcon name="clockRotateLeft" size={14} />
          </button>
          <SfarButton
            size="sm"
            variant="secondary"
            icon="eye"
            onClick={() => abrirDetalhe(row.id)}
          >
            {isFarmaceutico ? "Analisar / Ver" : "Detalhes"}
          </SfarButton>
        </div>
      ),
    },
  ];

  const temFiltro = Boolean(termo || categoria || status || setor || medicoId || dataInicio || dataFim);

  return (
    <>
      <PageHeader
        icon="clipboardList"
        title={isFarmaceutico ? "Fila e Histórico de Solicitações" : "Minhas Solicitações"}
        subtitle={
          isFarmaceutico
            ? "Analise pedidos, dispense por lote, controle prazos de retirada e confirme entregas."
            : "Acompanhe o andamento, prazos de retirada, confirmações de recebimento e timeline."
        }
        actions={
          isFarmaceutico ? (
            <SfarButton
              variant="primary"
              icon="warning"
              onClick={() => router.push("/sfar/farmaceutico/contingencia")}
            >
              Nova Contingência
            </SfarButton>
          ) : (
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => router.push("/sfar/medico/nova-solicitacao")}
            >
              Nova Solicitação Geral
            </SfarButton>
          )
        }
      />

      {isFarmaceutico && (
        <div className={ui.kpiGrid}>
          <KpiCard
            label="Abertas"
            value={indicadores.abertas}
            hint="Aguardando análise inicial"
            icon="clock"
            tone="info"
            onClick={() => setStatus("ABERTA")}
          />
          <KpiCard
            label="Em Análise"
            value={indicadores.emAnalise}
            hint="Em conferência pela farmácia"
            icon="search"
            tone="warning"
            onClick={() => setStatus("EM_ANALISE")}
          />
          <KpiCard
            label="Disponíveis para Retirada"
            value={indicadores.disponiveisRetirada + indicadores.atendidasParcialmente}
            hint="Aguardando retirada do médico"
            icon="boxOpen"
            tone="primary"
            onClick={() => setStatus("DISPONIVEL_PARA_RETIRADA")}
          />
          <KpiCard
            label="Kits / Devoluções"
            value={indicadores.kitsAguardandoDevolucao || 0}
            hint={`${indicadores.contingenciasPendentes || 0} contingência(s) pendente(s)`}
            icon="rotateLeft"
            tone="purple"
            onClick={() => setCategoria("DEVOLUCOES")}
          />
        </div>
      )}

      {/* Abas por categoria */}
      <div
        role="tablist"
        aria-label="Filtrar por categoria"
        style={{
          display: "flex",
          gap: 8,
          flexWrap: "wrap",
          marginBottom: 16,
          borderBottom: "1px solid var(--sfar-border)",
          paddingBottom: 12,
        }}
      >
        {ABAS_CATEGORIA.map((aba) => {
          const ativa = categoria === aba.key;
          return (
            <SfarButton
              key={aba.key || "todas"}
              size="sm"
              variant={ativa ? "primary" : "ghost"}
              icon={aba.icon}
              role="tab"
              aria-selected={ativa}
              onClick={() => setCategoria(aba.key)}
            >
              {aba.label}
            </SfarButton>
          );
        })}
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder={
              isFarmaceutico
                ? "Buscar por protocolo, médico, setor ou paciente..."
                : "Buscar por protocolo, setor ou paciente..."
            }
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
          />
        </div>

        <select
          className={ui.selectInput}
          aria-label="Filtrar por status"
          value={status}
          onChange={(e) => setStatus(e.target.value)}
        >
          <option value="">Todos os status</option>
          {Object.entries(STATUS_SOLICITACAO_META).map(([key, meta]) => (
            <option key={key} value={key}>
              {meta.label}
            </option>
          ))}
        </select>

        <input
          type="text"
          list="sfar-lista-setores-filtro"
          className={ui.selectInput}
          style={{ minWidth: 180 }}
          aria-label="Filtrar por setor"
          placeholder="Filtrar por setor..."
          value={setor}
          onChange={(e) => setSetor(e.target.value)}
        />
        <datalist id="sfar-lista-setores-filtro">
          {setoresSugestoes.map((s) => (
            <option key={s} value={s} />
          ))}
        </datalist>

        {isFarmaceutico && (
          <select
            className={ui.selectInput}
            aria-label="Filtrar por médico"
            value={medicoId}
            onChange={(e) => setMedicoId(e.target.value)}
          >
            <option value="">Todos os médicos</option>
            {medicos.map((m) => (
              <option key={m.id} value={m.id}>
                {m.nome} {m.crmv ? `(${m.crmv})` : ""}
              </option>
            ))}
          </select>
        )}

        <input
          key={`sol-data-inicio-${dateResetKey}`}
          type="date"
          className={ui.selectInput}
          style={{ width: 155 }}
          aria-label="Data inicial"
          value={dataInicio}
          onChange={(e) => {
            const val = e.target.value;
            setDataInicio(val);
            if (!val) setDateResetKey((k) => k + 1);
          }}
        />
        <input
          key={`sol-data-fim-${dateResetKey}`}
          type="date"
          className={ui.selectInput}
          style={{ width: 155 }}
          aria-label="Data final"
          value={dataFim}
          onChange={(e) => {
            const val = e.target.value;
            setDataFim(val);
            if (!val) setDateResetKey((k) => k + 1);
          }}
        />

        {temFiltro && (
          <SfarButton
            variant="ghost"
            size="sm"
            icon="close"
            onClick={() => {
              setTermo("");
              setCategoria("");
              setStatus("");
              setSetor("");
              setMedicoId("");
              setDataInicio("");
              setDataFim("");
              setDateResetKey((k) => k + 1);
            }}
          >
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      {periodoInvalido && (
        <p className={ui.formErrorText} style={{ margin: "-8px 0 12px" }}>
          A data inicial não pode ser posterior à data final. Ajuste o período para filtrar.
        </p>
      )}

      <DataTable
        columns={columns}
        data={solicitacoes}
        emptyIcon="clipboardList"
        emptyTitle={loading ? "Carregando solicitações..." : "Nenhuma solicitação encontrada"}
        emptyDescription={
          isFarmaceutico
            ? "Ajuste os filtros ou aguarde novas solicitações dos médicos."
            : "Abra sua primeira solicitação geral para acompanhar todo o atendimento por aqui."
        }
        emptyAction={
          !loading &&
          !isFarmaceutico &&
          !temFiltro && (
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => router.push("/sfar/medico/nova-solicitacao")}
            >
              Nova Solicitação Geral
            </SfarButton>
          )
        }
        footerText={`${solicitacoes.length} solicitação(ões) exibida(s)`}
      />
    </>
  );
}

export default SolicitacoesListManager;
