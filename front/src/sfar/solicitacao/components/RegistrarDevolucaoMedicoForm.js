import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
  EmptyState,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  listarSolicitacoesDevolviveisMedico,
  registrarDevolucaoMedico,
} from "../services/solicitacaoService";
import {
  STATUS_SOLICITACAO_META,
  CATEGORIA_SOLICITACAO_META,
  TIPOS_DEVOLUCAO,
  formatDateBr,
  formatDateTimeBr,
  formatQtdSolicitacao,
  parseQtdSolicitacao,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";
import dashStyles from "../../shared/components/SfarDashboard.module.css";

function RegistrarDevolucaoMedicoForm({ initialSolicitacaoId = null }) {
  const router = useRouter();
  const [devolviveis, setDevolviveis] = useState([]);
  const [loading, setLoading] = useState(true);
  const [solicitacaoId, setSolicitacaoId] = useState(
    initialSolicitacaoId ? String(initialSolicitacaoId) : ""
  );
  const [tipoDevolucao, setTipoDevolucao] = useState(TIPOS_DEVOLUCAO[0].value);
  const [motivoDevolucao, setMotivoDevolucao] = useState("");
  const [observacoesDevolucao, setObservacoesDevolucao] = useState("");
  const [quantidades, setQuantidades] = useState({});
  const [observacoesItem, setObservacoesItem] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    let active = true;
    async function load() {
      setLoading(true);
      try {
        const lista = await listarSolicitacoesDevolviveisMedico();
        if (!active) return;
        const arr = Array.isArray(lista) ? lista : [];
        setDevolviveis(arr);
        if (initialSolicitacaoId) {
          setSolicitacaoId(String(initialSolicitacaoId));
        } else if (arr.length > 0) {
          const kitPendente = arr.find((s) => s.status === "AGUARDANDO_DEVOLUCAO_KIT");
          setSolicitacaoId(String((kitPendente || arr[0]).id));
        }
      } catch (error) {
        toast.error(extractApiErrorMessage(error, "Não foi possível carregar as solicitações elegíveis para devolução."));
      } finally {
        if (active) setLoading(false);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, [initialSolicitacaoId]);

  const selecionada = useMemo(
    () => devolviveis.find((s) => String(s.id) === String(solicitacaoId)) || null,
    [devolviveis, solicitacaoId]
  );

  useEffect(() => {
    if (!selecionada) return;
    if (selecionada.categoria === "KIT_CIRURGICO") {
      setTipoDevolucao("SOBRA_KIT_CIRURGICO");
    }
    setQuantidades({});
    setObservacoesItem({});
  }, [selecionada]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selecionada || isSubmitting) return;

    if (!motivoDevolucao.trim()) {
      toast.warning("Informe o motivo da devolução.");
      return;
    }

    const itensPayload = [];
    for (const item of selecionada.itensDispensados || []) {
      const key = `${item.itemSolicitacaoId}_${item.loteId}`;
      const rawVal = quantidades[key];
      const qtd = rawVal === undefined || rawVal === "" ? 0 : parseQtdSolicitacao(rawVal);
      if (
        !Number.isFinite(qtd) ||
        qtd < 0 ||
        qtd > Number(item.quantidadeDispensada) + 0.0001 ||
        (!item.fracionavel && !Number.isInteger(qtd))
      ) {
        toast.warning(
          `Quantidade de devolução inválida para ${item.produtoNome} (máximo ${formatQtdSolicitacao(item.quantidadeDispensada)} ${item.unidadeMedida || ""}).`
        );
        return;
      }
      if (qtd > 0) {
        itensPayload.push({
          itemSolicitacaoId: item.itemSolicitacaoId,
          loteId: item.loteId,
          quantidadeInformada: qtd,
          observacao: (observacoesItem[key] || "").trim() || null,
        });
      }
    }

    if (selecionada.categoria !== "KIT_CIRURGICO" && itensPayload.length === 0) {
      toast.warning("Informe a quantidade de ao menos um material a devolver.");
      return;
    }

    setIsSubmitting(true);
    try {
      await registrarDevolucaoMedico(selecionada.id, {
        tipoDevolucao,
        motivoDevolucao: motivoDevolucao.trim(),
        observacoesDevolucao: observacoesDevolucao.trim() || null,
        itens: itensPayload,
      });
      toast.success("Devolução registrada e enviada para conferência da farmácia.");
      router.push(`/sfar/medico/solicitacoes/${selecionada.id}`);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível registrar a devolução."));
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <>
      <PageHeader
        icon="rotateLeft"
        title="Registrar Devolução de Materiais e Kits"
        subtitle="Informe materiais não utilizados ou sobras de kit cirúrgico para conferência pela farmácia."
        actions={
          <SfarButton
            variant="secondary"
            icon="arrowLeft"
            onClick={() => router.push("/sfar/medico")}
          >
            Voltar ao Painel
          </SfarButton>
        }
      />

      <div className={dashStyles.bannerInfo}>
        <SfarIcon name="circleInfo" size={18} />
        <span>
          Para <strong>kits cirúrgicos</strong>, mesmo quando todos os itens foram utilizados no procedimento,
          envie o registro para que a farmácia realize a conferência final e encerre o protocolo.
        </span>
      </div>

      {loading ? (
        <div style={{ padding: 28, textAlign: "center", color: "#6B7280" }}>
          Carregando solicitações entregues...
        </div>
      ) : devolviveis.length === 0 ? (
        <EmptyState
          icon="rotateLeft"
          title="Nenhuma solicitação elegível para devolução"
          description="Somente solicitações e kits cirúrgicos já entregues pela farmácia aparecem aqui."
          action={
            <SfarButton
              variant="primary"
              icon="clipboardList"
              onClick={() => router.push("/sfar/medico/solicitacoes")}
            >
              Ver Minhas Solicitações
            </SfarButton>
          }
        />
      ) : (
        <form onSubmit={handleSubmit}>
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
              1. Dados da Devolução
            </h2>
            <div className={ui.formGrid}>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel}>
                  Solicitação / Kit Vinculado <span className={ui.requiredMark}>*</span>
                </label>
                <select
                  className={ui.formControl}
                  value={solicitacaoId}
                  onChange={(e) => setSolicitacaoId(e.target.value)}
                >
                  {devolviveis.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.numeroProtocolo} · {CATEGORIA_SOLICITACAO_META[s.categoria]?.label || s.categoria} ·{" "}
                      {STATUS_SOLICITACAO_META[s.status]?.label || s.status}
                      {s.setor ? ` · Setor: ${s.setor}` : ""}
                      {s.animalNome ? ` · Paciente: ${s.animalNome}` : ""}
                    </option>
                  ))}
                </select>
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel}>
                  Tipo de Devolução <span className={ui.requiredMark}>*</span>
                </label>
                <select
                  className={ui.formControl}
                  value={tipoDevolucao}
                  onChange={(e) => setTipoDevolucao(e.target.value)}
                >
                  {TIPOS_DEVOLUCAO.map((t) => (
                    <option key={t.value} value={t.value}>
                      {t.label}
                    </option>
                  ))}
                </select>
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel}>
                  Motivo da Devolução <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  type="text"
                  className={ui.formControl}
                  placeholder="Ex.: Encerramento do procedimento cirúrgico / sobra íntegra"
                  value={motivoDevolucao}
                  onChange={(e) => setMotivoDevolucao(e.target.value)}
                />
              </div>

              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel}>Observações</label>
                <textarea
                  className={`${ui.formControl} ${ui.formTextarea}`}
                  rows={2}
                  placeholder="Informações sobre integridade de embalagens, descarte ou uso..."
                  value={observacoesDevolucao}
                  onChange={(e) => setObservacoesDevolucao(e.target.value)}
                />
              </div>
            </div>
          </section>

          {selecionada && (
            <section
              style={{
                background: "#FFFFFF",
                border: "1px solid #E5E7EB",
                borderRadius: 14,
                padding: 20,
                marginBottom: 18,
              }}
            >
              <div
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  marginBottom: 12,
                  flexWrap: "wrap",
                  gap: 8,
                }}
              >
                <h2 style={{ fontSize: 15, fontWeight: 600, margin: 0 }}>
                  2. Materiais Dispensados ({selecionada.numeroProtocolo})
                </h2>
                {selecionada.dataLimiteDevolucaoKit && (
                  <StatusBadge tone="purple" icon="clock">
                    Prazo devolução: {formatDateTimeBr(selecionada.dataLimiteDevolucaoKit)}
                  </StatusBadge>
                )}
              </div>

              <div className={ui.tableScroll}>
                <table className={ui.table}>
                  <thead>
                    <tr>
                      <th>Produto</th>
                      <th>Lote / Validade</th>
                      <th>Dispensado</th>
                      <th style={{ width: 150 }}>Qtd. Devolvida</th>
                      <th>Observação</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(selecionada.itensDispensados || []).map((item) => {
                      const key = `${item.itemSolicitacaoId}_${item.loteId}`;
                      return (
                        <tr key={key}>
                          <td>
                            <div style={{ fontWeight: 600 }}>{item.produtoNome}</div>
                            <div style={{ fontSize: 12, color: "#6B7280" }}>
                              {item.produtoCodigo} · {item.unidadeMedida}
                            </div>
                          </td>
                          <td>
                            <div>{item.numeroLote}</div>
                            <div style={{ fontSize: 12, color: "#6B7280" }}>
                              Val.: {formatDateBr(item.dataValidade)}
                            </div>
                          </td>
                          <td>
                            <strong>
                              {formatQtdSolicitacao(item.quantidadeDispensada)} {item.unidadeMedida}
                            </strong>
                          </td>
                          <td>
                            <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
                              <input
                                type="number"
                                min={0}
                                max={item.quantidadeDispensada}
                                step={item.fracionavel ? "any" : "1"}
                                className={ui.formControl}
                                value={quantidades[key] ?? "0"}
                                onChange={(e) =>
                                  setQuantidades((prev) => ({
                                    ...prev,
                                    [key]: e.target.value,
                                  }))
                                }
                              />
                              <span style={{ fontSize: 12, color: "#6B7280", whiteSpace: "nowrap" }}>
                                {item.unidadeMedida}
                              </span>
                            </div>
                          </td>
                          <td>
                            <input
                              type="text"
                              className={ui.formControl}
                              placeholder="Ex.: lacre intacto"
                              value={observacoesItem[key] || ""}
                              onChange={(e) =>
                                setObservacoesItem((prev) => ({
                                  ...prev,
                                  [key]: e.target.value,
                                }))
                              }
                            />
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, marginTop: 18 }}>
                <SfarButton
                  variant="secondary"
                  icon="close"
                  onClick={() => router.push("/sfar/medico")}
                >
                  Cancelar
                </SfarButton>
                <SfarButton
                  type="submit"
                  variant="primary"
                  icon="check"
                  disabled={isSubmitting}
                >
                  {isSubmitting ? "Enviando..." : "Enviar Devolução para Conferência"}
                </SfarButton>
              </div>
            </section>
          )}
        </form>
      )}
    </>
  );
}

export default RegistrarDevolucaoMedicoForm;
