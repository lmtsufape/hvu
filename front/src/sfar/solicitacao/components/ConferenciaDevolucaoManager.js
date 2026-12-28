import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  buscarDetalheSolicitacaoFarmaceutico,
  conferirDevolucaoFarmaceutico,
} from "../services/solicitacaoService";
import {
  DESTINACAO_ITEM_META,
  STATUS_SOLICITACAO_META,
  formatDateBr,
  formatDateTimeBr,
  formatQtdSolicitacao,
  validateConferenciaDevolucaoForm,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";
import { gerarSolicitacaoPdf } from "../utils/kitDocumentosPdf";

function ConferenciaDevolucaoManager({ solicitacaoId }) {
  const router = useRouter();
  const [detalhe, setDetalhe] = useState(null);
  const [loading, setLoading] = useState(true);
  const [linhas, setLinhas] = useState([]);
  const [observacoesFarmaceutico, setObservacoesFarmaceutico] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  const carregar = useCallback(async () => {
    if (!solicitacaoId) return;
    setLoading(true);
    try {
      const data = await buscarDetalheSolicitacaoFarmaceutico(solicitacaoId);
      setDetalhe(data);
      setObservacoesFarmaceutico(data.observacoesFarmaceutico || "");

      // Monta linhas iniciais a partir das dispensações ativas e devoluções declaradas pelo médico
      const devolvidoPorChave = {};
      (data.devolucoesInformadas || []).forEach((d) => {
        const key = `${d.itemSolicitacaoId}_${d.loteId}`;
        devolvidoPorChave[key] = (devolvidoPorChave[key] || 0) + Number(d.quantidadeInformada || 0);
      });

      const iniciais = [];
      let seq = 1;
      (data.itens || []).forEach((item) => {
        const dispsAtivas = (item.dispensacoes || []).filter((d) => !d.estornada);
        const porLote = {};
        dispsAtivas.forEach((d) => {
          if (!porLote[d.loteId]) {
            porLote[d.loteId] = {
              loteId: d.loteId,
              numeroLote: d.numeroLote,
              dataValidade: d.dataValidade,
              quantidadeDispensada: 0,
              numeroReceituario: d.numeroReceituario || "",
            };
          }
          porLote[d.loteId].quantidadeDispensada += Number(d.quantidadeDispensada || 0);
        });

        Object.values(porLote).forEach((loteInfo) => {
          const key = `${item.id}_${loteInfo.loteId}`;
          const qtdDev = Math.min(devolvidoPorChave[key] || 0, loteInfo.quantidadeDispensada);
          const qtdUso = Math.max(0, loteInfo.quantidadeDispensada - qtdDev);

          if (qtdDev > 0) {
            iniciais.push({
              uid: `row-${seq++}`,
              itemSolicitacaoId: item.id,
              produtoCodigo: item.produtoCodigo,
              produtoNome: item.produtoNome,
              unidadeMedida: item.unidadeMedida,
              fracionavel: Boolean(item.fracionavel),
              exigeReceituario: Boolean(item.exigeReceituario),
              loteId: loteInfo.loteId,
              numeroLote: loteInfo.numeroLote,
              dataValidade: loteInfo.dataValidade,
              quantidadeDispensada: loteInfo.quantidadeDispensada,
              destinacao: "RETORNO_ESTOQUE",
              quantidade: String(qtdDev),
              numeroReceituario: "",
              justificativa: "",
              observacao: "",
            });
          }
          if (qtdUso > 0 || qtdDev === 0) {
            iniciais.push({
              uid: `row-${seq++}`,
              itemSolicitacaoId: item.id,
              produtoCodigo: item.produtoCodigo,
              produtoNome: item.produtoNome,
              unidadeMedida: item.unidadeMedida,
              fracionavel: Boolean(item.fracionavel),
              exigeReceituario: Boolean(item.exigeReceituario),
              loteId: loteInfo.loteId,
              numeroLote: loteInfo.numeroLote,
              dataValidade: loteInfo.dataValidade,
              quantidadeDispensada: loteInfo.quantidadeDispensada,
              destinacao: "BAIXA_USO",
              quantidade: String(qtdUso > 0 ? qtdUso : loteInfo.quantidadeDispensada),
              numeroReceituario: loteInfo.numeroReceituario || "",
              justificativa: "",
              observacao: "",
            });
          }
        });
      });

      setLinhas(iniciais);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os dados para conferência."));
    } finally {
      setLoading(false);
    }
  }, [solicitacaoId]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const handleAlterarLinha = (uid, campo, valor) => {
    setLinhas((prev) =>
      prev.map((l) => (l.uid === uid ? { ...l, [campo]: valor } : l))
    );
  };

  const handleDuplicarLinha = (linha) => {
    setLinhas((prev) => [
      ...prev,
      {
        ...linha,
        uid: `row-${Date.now()}-${Math.random()}`,
        destinacao: "DESCARTE_AVARIA",
        quantidade: 1,
        justificativa: "",
        observacao: "",
      },
    ]);
  };

  const handleRemoverLinha = (uid) => {
    setLinhas((prev) => prev.filter((l) => l.uid !== uid));
  };

  const handleConcluirConferencia = async (e) => {
    e.preventDefault();
    if (!detalhe || isSubmitting) return;

    const { erros, itens } = validateConferenciaDevolucaoForm(linhas);
    if (erros.length > 0) {
      toast.warning(erros[0]);
      return;
    }

    setIsSubmitting(true);
    try {
      const atualizada = await conferirDevolucaoFarmaceutico(detalhe.id, {
        observacoesFarmaceutico: observacoesFarmaceutico.trim() || null,
        itens,
      });
      setDetalhe(atualizada);
      toast.success("Conferência concluída com sucesso. Estoque e status atualizados.");
      router.push(`/sfar/farmaceutico/solicitacoes/${detalhe.id}`);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível concluir a conferência de devolução."));
    } finally {
      setIsSubmitting(false);
    }
  };

  if (loading) {
    return <div style={{ padding: 28, textAlign: "center", color: "#6B7280" }}>Carregando conferência...</div>;
  }

  if (!detalhe) {
    return (
      <div style={{ padding: 28, textAlign: "center", color: "#6B7280" }}>
        Solicitação não encontrada.
      </div>
    );
  }

  const statusMeta = STATUS_SOLICITACAO_META[detalhe.status] || { label: detalhe.status, tone: "neutral" };
  const podeConferir =
    detalhe.status === "CONFERENCIA_KIT" || detalhe.status === "AGUARDANDO_DEVOLUCAO_KIT";

  return (
    <>
      <PageHeader
        icon="clipboardCheck"
        title={`Conferência de Devolução · ${detalhe.numeroProtocolo}`}
        subtitle={`Médico: ${detalhe.medicoNome} (${detalhe.medicoCrmv || "—"})${detalhe.setor ? ` · Setor: ${detalhe.setor}` : ""} · Prazo devolução: ${formatDateTimeBr(detalhe.dataLimiteDevolucaoKit)}`}
        actions={
          <>
            <SfarButton
              variant="secondary"
              icon="filePdf"
              onClick={() => gerarSolicitacaoPdf(detalhe, { incluirHistorico: false })}
            >
              PDF (Sem Histórico)
            </SfarButton>
            <SfarButton
              variant="secondary"
              icon="clockRotateLeft"
              onClick={() => gerarSolicitacaoPdf(detalhe, { incluirHistorico: true })}
            >
              PDF (Com Histórico)
            </SfarButton>
            <SfarButton
              variant="secondary"
              icon="arrowLeft"
              onClick={() => router.push(`/sfar/farmaceutico/solicitacoes/${detalhe.id}`)}
            >
              Voltar ao Detalhe
            </SfarButton>
          </>
        }
      />

      <div style={{ display: "flex", gap: 10, flexWrap: "wrap", marginBottom: 18 }}>
        <StatusBadge tone={statusMeta.tone} icon={statusMeta.icon}>
          {statusMeta.label}
        </StatusBadge>
        {detalhe.motivoDevolucao && (
          <StatusBadge tone="info" icon="circleInfo">
            Motivo médico: {detalhe.motivoDevolucao}
          </StatusBadge>
        )}
      </div>

      {!podeConferir ? (
        <div
          style={{
            background: "#FFFFFF",
            border: "1px solid #E5E7EB",
            borderRadius: 14,
            padding: 20,
            color: "#374151",
          }}
        >
          Esta solicitação já teve sua conferência concluída ou não está em fase de devolução.
        </div>
      ) : (
        <form onSubmit={handleConcluirConferencia}>
          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 20,
              marginBottom: 18,
            }}
          >
            <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0" }}>
              Destinação por Item e Lote
            </h2>
            <p style={{ fontSize: 13, color: "#6B7280", margin: "0 0 14px 0" }}>
              Defina a destinação de cada item dispensado. Itens marcados como{" "}
              <strong>Retorno ao Estoque</strong> são reintegrados automaticamente ao lote original; descartes e
              extravios exigem justificativa; itens controlados em <strong>Baixa por Uso</strong> exigem número de
              receituário.
            </p>

            <div className={ui.tableScroll}>
              <table className={ui.table}>
                <thead>
                  <tr>
                    <th>Produto / Lote</th>
                    <th>Dispensado</th>
                    <th style={{ minWidth: 220 }}>Destinação</th>
                    <th style={{ width: 95 }}>Qtd.</th>
                    <th style={{ minWidth: 160 }}>Receituário / Justificativa</th>
                    <th className={ui.alignRight}>Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {linhas.map((linha) => {
                    const meta = DESTINACAO_ITEM_META[linha.destinacao];
                    const precisaJust = Boolean(meta?.exigeJustificativa);
                    const precisaRec =
                      linha.destinacao === "BAIXA_USO" && Boolean(linha.exigeReceituario);

                    return (
                      <tr key={linha.uid}>
                        <td>
                          <div style={{ fontWeight: 600 }}>{linha.produtoNome}</div>
                          <div style={{ fontSize: 12, color: "#6B7280" }}>
                            Lote {linha.numeroLote} · Val.: {formatDateBr(linha.dataValidade)}
                          </div>
                        </td>
                        <td>
                          <strong>
                            {formatQtdSolicitacao(linha.quantidadeDispensada)} {linha.unidadeMedida || ""}
                          </strong>
                        </td>
                        <td>
                          <select
                            className={ui.formControl}
                            value={linha.destinacao}
                            onChange={(e) => handleAlterarLinha(linha.uid, "destinacao", e.target.value)}
                          >
                            {Object.entries(DESTINACAO_ITEM_META).map(([k, v]) => (
                              <option key={k} value={k}>
                                {v.label}
                              </option>
                            ))}
                          </select>
                        </td>
                        <td>
                          <div style={{ display: "flex", alignItems: "center", gap: 4 }}>
                            <input
                              type="number"
                              min={linha.fracionavel ? "0.001" : "1"}
                              max={linha.quantidadeDispensada}
                              step={linha.fracionavel ? "any" : "1"}
                              className={ui.formControl}
                              value={linha.quantidade}
                              onChange={(e) =>
                                handleAlterarLinha(linha.uid, "quantidade", e.target.value)
                              }
                            />
                            {linha.unidadeMedida && (
                              <span style={{ fontSize: 11, color: "#6B7280", whiteSpace: "nowrap" }}>
                                {linha.unidadeMedida}
                              </span>
                            )}
                          </div>
                        </td>
                        <td>
                          {precisaRec && (
                            <input
                              type="text"
                              className={ui.formControl}
                              style={{ marginBottom: precisaJust ? 6 : 0 }}
                              placeholder="Nº do receituário *"
                              value={linha.numeroReceituario}
                              onChange={(e) =>
                                handleAlterarLinha(linha.uid, "numeroReceituario", e.target.value)
                              }
                            />
                          )}
                          {precisaJust && (
                            <input
                              type="text"
                              className={ui.formControl}
                              placeholder="Justificativa obrigatória *"
                              value={linha.justificativa}
                              onChange={(e) =>
                                handleAlterarLinha(linha.uid, "justificativa", e.target.value)
                              }
                            />
                          )}
                          {!precisaRec && !precisaJust && (
                            <input
                              type="text"
                              className={ui.formControl}
                              placeholder="Observação opcional"
                              value={linha.observacao}
                              onChange={(e) =>
                                handleAlterarLinha(linha.uid, "observacao", e.target.value)
                              }
                            />
                          )}
                        </td>
                        <td className={ui.alignRight}>
                          <div className={ui.actionsCell}>
                            <button
                              type="button"
                              className={ui.iconBtn}
                              title="Dividir em outra destinação"
                              onClick={() => handleDuplicarLinha(linha)}
                            >
                              <SfarIcon name="plus" size={13} />
                            </button>
                            {linhas.length > 1 && (
                              <button
                                type="button"
                                className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
                                title="Remover linha"
                                onClick={() => handleRemoverLinha(linha.uid)}
                              >
                                <SfarIcon name="trash" size={13} />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>

            <div className={`${ui.formGroup} ${ui.formGroupFull}`} style={{ marginTop: 16 }}>
              <label className={ui.formLabel}>Observações Finais do Farmacêutico</label>
              <textarea
                className={`${ui.formControl} ${ui.formTextarea}`}
                rows={2}
                placeholder="Parecer técnico de conferência da devolução..."
                value={observacoesFarmaceutico}
                onChange={(e) => setObservacoesFarmaceutico(e.target.value)}
              />
            </div>

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, marginTop: 18 }}>
              <SfarButton
                variant="secondary"
                icon="close"
                onClick={() => router.push(`/sfar/farmaceutico/solicitacoes/${detalhe.id}`)}
              >
                Cancelar
              </SfarButton>
              <SfarButton
                type="submit"
                variant="primary"
                icon="check"
                disabled={isSubmitting}
              >
                {isSubmitting ? "Concluindo..." : "Concluir Conferência e Atualizar Estoque"}
              </SfarButton>
            </div>
          </section>
        </form>
      )}
    </>
  );
}

export default ConferenciaDevolucaoManager;
