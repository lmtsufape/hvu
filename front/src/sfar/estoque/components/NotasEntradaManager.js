import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import PdfViewerModal from "../../shared/components/PdfViewerModal";
import {
  PageHeader,
  SfarButton,
  KpiCard,
  StatusBadge,
  FilterBar,
  DataTable,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import { listarOpcoesFornecedores } from "../../fornecedor/services/fornecedorService";
import {
  listarNotasEntrada,
  buscarNotaEntradaPorId,
  anexarPdfNotaEntrada,
  baixarPdfNotaEntradaBlob,
} from "../services/estoqueService";
import {
  formatDateBr,
  formatDateTimeBr,
  formatCurrencyBRL,
  formatQtd,
  validatePdfFile,
  extractApiErrorMessage,
  SITUACAO_LOTE_META,
} from "../utils/estoqueUtils";
import EntradaAvulsaModal from "./EntradaAvulsaModal";
import EditarNotaEntradaModal from "./EditarNotaEntradaModal";

function NotasEntradaManager() {
  const router = useRouter();
  const [notas, setNotas] = useState([]);
  const [fornecedores, setFornecedores] = useState([]);
  const [loading, setLoading] = useState(true);

  const [termo, setTermo] = useState("");
  const [fornecedorId, setFornecedorId] = useState("");
  const [dataInicio, setDataInicio] = useState("");
  const [dataFim, setDataFim] = useState("");
  const [dateResetKey, setDateResetKey] = useState(0);

  const [detalhe, setDetalhe] = useState(null);
  const [loadingDetalhe, setLoadingDetalhe] = useState(false);
  const [avulsaOpen, setAvulsaOpen] = useState(false);
  const [editNotaId, setEditNotaId] = useState(null);

  const [pdfModal, setPdfModal] = useState({ open: false, notaId: null, titulo: "", nome: "" });
  const [uploadingNotaId, setUploadingNotaId] = useState(null);
  const fileInputRef = useRef(null);
  const uploadTargetNotaIdRef = useRef(null);

  useEffect(() => {
    listarOpcoesFornecedores()
      .then((data) => setFornecedores(Array.isArray(data) ? data : []))
      .catch(() => setFornecedores([]));
  }, []);

  const periodoInvalido = Boolean(dataInicio && dataFim && dataInicio > dataFim);

  const carregarNotas = useCallback(async () => {
    if (dataInicio && dataFim && dataInicio > dataFim) {
      return;
    }
    setLoading(true);
    try {
      const data = await listarNotasEntrada({
        termo,
        fornecedorId: fornecedorId || undefined,
        dataInicio: dataInicio || undefined,
        dataFim: dataFim || undefined,
      });
      setNotas(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível carregar as notas de entrada.")
      );
    } finally {
      setLoading(false);
    }
  }, [termo, fornecedorId, dataInicio, dataFim]);

  useEffect(() => {
    const timer = setTimeout(() => {
      carregarNotas();
    }, 220);
    return () => clearTimeout(timer);
  }, [carregarNotas]);

  const resumo = useMemo(() => {
    const valorSoma = notas.reduce((acc, n) => acc + Number(n.valorTotal || 0), 0);
    const comPdf = notas.filter((n) => n.possuiPdf).length;
    return { total: notas.length, valorSoma, comPdf };
  }, [notas]);

  const abrirDetalhe = async (notaId) => {
    setLoadingDetalhe(true);
    try {
      const data = await buscarNotaEntradaPorId(notaId);
      setDetalhe(data);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os detalhes da nota."));
    } finally {
      setLoadingDetalhe(false);
    }
  };

  const abrirPdf = (nota) => {
    setPdfModal({
      open: true,
      notaId: nota.id,
      titulo: `Nota Fiscal ${nota.numeroNotaFiscal}`,
      nome: nota.arquivoPdfNome || `nota-fiscal-${nota.numeroNotaFiscal}.pdf`,
    });
  };

  const iniciarAnexoPdf = (notaId) => {
    if (uploadingNotaId !== null) return;
    uploadTargetNotaIdRef.current = notaId;
    if (fileInputRef.current) {
      fileInputRef.current.value = "";
      fileInputRef.current.click();
    }
  };

  const handleFileChange = async (event) => {
    if (uploadingNotaId !== null) return;
    const file = event.target.files?.[0];
    const notaId = uploadTargetNotaIdRef.current;
    if (!file || !notaId) return;

    const erro = validatePdfFile(file);
    if (erro) {
      toast.error(erro);
      return;
    }

    setUploadingNotaId(notaId);
    try {
      const atualizada = await anexarPdfNotaEntrada(notaId, file);
      toast.success("PDF da nota fiscal anexado com sucesso.");
      if (detalhe?.id === notaId) {
        setDetalhe(atualizada);
      }
      await carregarNotas();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível anexar o PDF da nota fiscal."));
    } finally {
      setUploadingNotaId(null);
    }
  };

  const loadPdfBlob = useCallback(() => {
    if (!pdfModal.notaId) return Promise.resolve(null);
    return baixarPdfNotaEntradaBlob(pdfModal.notaId);
  }, [pdfModal.notaId]);

  const columns = [
    {
      key: "numeroNotaFiscal",
      label: "Nota Fiscal",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
            {row.numeroNotaFiscal}
            {row.serie ? ` · Série ${row.serie}` : ""}
          </div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
            {row.quantidadeItens} {row.quantidadeItens === 1 ? "lote" : "lotes"}
          </div>
        </div>
      ),
    },
    {
      key: "dataRecebimento",
      label: "Entrada / Emissão",
      render: (row) => (
        <div>
          <div>{formatDateBr(row.dataRecebimento)}</div>
          <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
            Emissão: {formatDateBr(row.dataEmissao)}
          </div>
        </div>
      ),
    },
    {
      key: "fornecedorNome",
      label: "Fornecedor",
      render: (row) => row.fornecedorNome,
    },
    {
      key: "atesteTecnico",
      label: "Ateste Técnico / Processo",
      render: (row) => (
        <div>
          <div>{row.atesteTecnico}</div>
          {row.processoVinculado && (
            <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
              Processo: {row.processoVinculado}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "valorTotal",
      label: "Valor Total",
      align: "right",
      render: (row) => (
        <span style={{ fontWeight: 600 }}>{formatCurrencyBRL(row.valorTotal)}</span>
      ),
    },
    {
      key: "pdf",
      label: "PDF",
      render: (row) =>
        row.possuiPdf ? (
          <StatusBadge tone="success" icon="filePdf">
            Anexado
          </StatusBadge>
        ) : (
          <StatusBadge tone="neutral">Sem PDF</StatusBadge>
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
            title="Ver detalhes e lotes"
            aria-label={`Ver detalhes da NF ${row.numeroNotaFiscal}`}
            onClick={() => abrirDetalhe(row.id)}
          >
            <SfarIcon name="eye" size={14} />
          </button>
          <button
            type="button"
            className={ui.iconBtn}
            title="Editar dados da Nota Fiscal"
            aria-label={`Editar NF ${row.numeroNotaFiscal}`}
            onClick={() => setEditNotaId(row.id)}
          >
            <SfarIcon name="edit" size={14} />
          </button>
          {row.possuiPdf ? (
            <button
              type="button"
              className={ui.iconBtn}
              title="Visualizar PDF da Nota Fiscal"
              aria-label={`Visualizar PDF da NF ${row.numeroNotaFiscal}`}
              onClick={() => abrirPdf(row)}
            >
              <SfarIcon name="filePdf" size={14} />
            </button>
          ) : (
            <button
              type="button"
              className={ui.iconBtn}
              title="Anexar PDF da Nota Fiscal"
              aria-label={`Anexar PDF da NF ${row.numeroNotaFiscal}`}
              disabled={uploadingNotaId !== null}
              onClick={() => iniciarAnexoPdf(row.id)}
            >
              <SfarIcon name="plus" size={14} />
            </button>
          )}
        </div>
      ),
    },
  ];

  const temFiltro = Boolean(termo || fornecedorId || dataInicio || dataFim);

  return (
    <>
      <input
        ref={fileInputRef}
        type="file"
        accept="application/pdf,.pdf"
        style={{ display: "none" }}
        onChange={handleFileChange}
      />

      <PageHeader
        icon="fileInvoice"
        title="Notas Fiscais de Entrada"
        subtitle="Registre entradas de medicamentos e insumos vinculados a fornecedores, lotes e arquivo PDF da nota."
        actions={
          <>
            <SfarButton
              variant="secondary"
              icon="boxes"
              onClick={() => setAvulsaOpen(true)}
            >
              Entrada Avulsa
            </SfarButton>
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => router.push("/sfar/farmaceutico/notas-entrada/nova")}
            >
              Nova Nota Fiscal
            </SfarButton>
          </>
        }
      />

      <div className={ui.kpiGrid}>
        <KpiCard
          label="Notas registradas"
          value={loading ? "..." : resumo.total}
          hint="No filtro atual"
          icon="fileInvoice"
          tone="primary"
        />
        <KpiCard
          label="Valor total recebido"
          value={loading ? "..." : formatCurrencyBRL(resumo.valorSoma)}
          hint="Soma das notas filtradas"
          icon="chart"
          tone="info"
        />
        <KpiCard
          label="Notas com PDF anexado"
          value={loading ? "..." : resumo.comPdf}
          hint="Disponíveis para visualização"
          icon="filePdf"
          tone="purple"
        />
      </div>

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Buscar por NF, processo, ateste ou fornecedor..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
            aria-label="Buscar notas de entrada"
          />
        </div>

        <select
          className={ui.selectInput}
          value={fornecedorId}
          onChange={(e) => setFornecedorId(e.target.value)}
          aria-label="Filtrar por fornecedor"
        >
          <option value="">Todos os fornecedores</option>
          {fornecedores.map((f) => (
            <option key={f.id} value={f.id}>
              {f.nome}
            </option>
          ))}
        </select>

        <input
          key={`nf-inicio-${dateResetKey}`}
          type="date"
          className={ui.selectInput}
          style={{ width: 150, minWidth: 140 }}
          value={dataInicio}
          onChange={(e) => setDataInicio(e.target.value)}
          aria-label="Data inicial de entrada"
          title="Data inicial de entrada"
        />

        <input
          key={`nf-fim-${dateResetKey}`}
          type="date"
          className={ui.selectInput}
          style={{ width: 150, minWidth: 140 }}
          value={dataFim}
          onChange={(e) => setDataFim(e.target.value)}
          aria-label="Data final de entrada"
          title="Data final de entrada"
        />

        {temFiltro && (
          <SfarButton
            variant="ghost"
            icon="close"
            onClick={() => {
              setTermo("");
              setFornecedorId("");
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
        data={notas}
        emptyIcon="fileInvoice"
        emptyTitle={loading ? "Carregando notas de entrada..." : "Nenhuma nota de entrada encontrada"}
        emptyDescription={
          temFiltro
            ? "Ajuste os filtros ou o período para localizar outras notas fiscais."
            : "Registre a primeira nota fiscal para gerar lotes rastreáveis no estoque."
        }
        emptyAction={
          !loading &&
          !temFiltro && (
            <SfarButton
              variant="primary"
              icon="plus"
              onClick={() => router.push("/sfar/farmaceutico/notas-entrada/nova")}
            >
              Registrar Nota Fiscal
            </SfarButton>
          )
        }
        footerText={`${notas.length} nota(s) fiscal(is) listada(s)`}
      />

      {(detalhe || loadingDetalhe) && (
        <div
          className={ui.modalBackdrop}
          role="dialog"
          aria-modal="true"
          aria-label="Detalhes da Nota Fiscal"
        >
          <div className={ui.modalDialog} style={{ maxWidth: 860, width: "94vw" }}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="fileInvoice" size={18} />
                <h2 className={ui.modalTitle}>
                  {detalhe ? `Nota Fiscal ${detalhe.numeroNotaFiscal}` : "Carregando nota fiscal..."}
                </h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() => setDetalhe(null)}
                disabled={uploadingNotaId !== null}
                aria-label="Fechar detalhes"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>

            <div className={ui.modalBody}>
              {loadingDetalhe && <p style={{ margin: 0 }}>Carregando itens e lotes...</p>}
              {!loadingDetalhe && detalhe && (
                <>
                  <div className={ui.formGrid} style={{ marginBottom: 18 }}>
                    <div>
                      <div className={ui.formLabel}>Fornecedor</div>
                      <div>{detalhe.fornecedorNome}</div>
                    </div>
                    <div>
                      <div className={ui.formLabel}>Valor Total</div>
                      <div style={{ fontWeight: 700 }}>{formatCurrencyBRL(detalhe.valorTotal)}</div>
                    </div>
                    <div>
                      <div className={ui.formLabel}>Emissão / Entrada</div>
                      <div>
                        {formatDateBr(detalhe.dataEmissao)} · {formatDateBr(detalhe.dataRecebimento)}
                      </div>
                    </div>
                    <div>
                      <div className={ui.formLabel}>Registrado por</div>
                      <div>
                        {detalhe.farmaceuticoNome} ({detalhe.farmaceuticoCrf}) ·{" "}
                        {formatDateTimeBr(detalhe.criadoEm)}
                      </div>
                    </div>
                    <div>
                      <div className={ui.formLabel}>Ateste Técnico</div>
                      <div>{detalhe.atesteTecnico}</div>
                    </div>
                    <div>
                      <div className={ui.formLabel}>Processo Vinculado</div>
                      <div>{detalhe.processoVinculado || "—"}</div>
                    </div>
                  </div>

                  {detalhe.observacao && (
                    <div style={{ marginBottom: 16 }}>
                      <div className={ui.formLabel}>Observações</div>
                      <div>{detalhe.observacao}</div>
                    </div>
                  )}

                  <h3 style={{ margin: "12px 0 8px", fontSize: 15, fontWeight: 600 }}>
                    Lotes gerados ({detalhe.itens?.length || 0})
                  </h3>

                  <div style={{ overflowX: "auto" }}>
                    <table className={ui.table}>
                      <thead>
                        <tr>
                          <th>Produto</th>
                          <th>Lote / Fabricante</th>
                          <th>Validade</th>
                          <th>Qtd. Inicial / Atual</th>
                          <th>Unitário</th>
                          <th>Situação</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(detalhe.itens || []).map((item) => {
                          const meta = SITUACAO_LOTE_META[item.situacao] || {
                            label: item.situacao,
                            tone: "neutral",
                          };
                          return (
                            <tr key={item.loteId}>
                              <td>
                                <div style={{ fontWeight: 600 }}>{item.produtoNome}</div>
                                <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                                  {item.produtoCodigo} · {item.unidadeMedida}
                                </div>
                              </td>
                              <td>
                                <div>{item.numeroLote}</div>
                                <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                                  {item.fabricante}
                                  {item.localizacaoArmazenamento
                                    ? ` · ${item.localizacaoArmazenamento}`
                                    : ""}
                                </div>
                              </td>
                              <td>{formatDateBr(item.dataValidade)}</td>
                              <td>
                                <div>
                                  {item.quantidadeInicial} / <strong>{item.quantidadeAtual}</strong>{" "}
                                  {item.unidadeMedida}
                                </div>
                                {item.fracionavel && item.conteudoPorUnidade && (
                                  <div style={{ fontSize: 12, color: "var(--sfar-primary)" }}>
                                    {formatQtd(item.conteudoPorUnidade)} {item.unidadeConteudo || "mL"}/{item.unidadeMedida} ·{" "}
                                    Saldo: {formatQtd(item.saldoTotalConteudo)} {item.unidadeConteudo || "mL"}
                                  </div>
                                )}
                              </td>
                              <td>{formatCurrencyBRL(item.valorUnitarioCompra)}</td>
                              <td>
                                <StatusBadge tone={meta.tone} icon={meta.icon}>
                                  {meta.label}
                                </StatusBadge>
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </div>

            <div className={ui.modalFooter}>
              {detalhe && (
                <SfarButton
                  variant="secondary"
                  icon="edit"
                  disabled={uploadingNotaId !== null}
                  onClick={() => setEditNotaId(detalhe.id)}
                >
                  Editar Dados
                </SfarButton>
              )}
              {detalhe?.possuiPdf ? (
                <SfarButton
                  variant="secondary"
                  icon="filePdf"
                  onClick={() => abrirPdf(detalhe)}
                >
                  Visualizar PDF
                </SfarButton>
              ) : (
                detalhe && (
                  <SfarButton
                    variant="secondary"
                    icon="plus"
                    disabled={uploadingNotaId !== null}
                    onClick={() => iniciarAnexoPdf(detalhe.id)}
                  >
                    {uploadingNotaId === detalhe.id ? "Anexando..." : "Anexar PDF"}
                  </SfarButton>
                )
              )}
              <SfarButton
                variant="primary"
                disabled={uploadingNotaId !== null}
                onClick={() => setDetalhe(null)}
              >
                Fechar
              </SfarButton>
            </div>
          </div>
        </div>
      )}

      <PdfViewerModal
        open={pdfModal.open}
        title={pdfModal.titulo}
        fileName={pdfModal.nome}
        loadPdfBlob={loadPdfBlob}
        onClose={() => setPdfModal({ open: false, notaId: null, titulo: "", nome: "" })}
      />

      <EntradaAvulsaModal
        open={avulsaOpen}
        onClose={() => setAvulsaOpen(false)}
      />

      <EditarNotaEntradaModal
        open={editNotaId !== null}
        notaId={editNotaId}
        fornecedores={fornecedores}
        onClose={() => setEditNotaId(null)}
        onSaved={(atualizada) => {
          if (detalhe?.id === atualizada?.id) {
            setDetalhe(atualizada);
          }
          carregarNotas();
        }}
      />
    </>
  );
}

export default NotasEntradaManager;
