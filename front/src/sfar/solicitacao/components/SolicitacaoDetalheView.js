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
  buscarDetalheSolicitacaoMedico,
  buscarDetalheSolicitacaoFarmaceutico,
  iniciarAnaliseSolicitacao,
  autorizarUrgenciaKit,
  dispensarItensSolicitacao,
  prorrogarRetiradaSolicitacao,
  prorrogarDevolucaoKitSolicitacao,
  regularizarContingencia,
  confirmarEntregaFarmaceutico,
  confirmarRecebimentoMedico,
  cancelarSolicitacaoMedico,
  cancelarSolicitacaoFarmaceutico,
  listarLotesDisponiveisParaDispensacao,
} from "../services/solicitacaoService";
import {
  STATUS_SOLICITACAO_META,
  CATEGORIA_SOLICITACAO_META,
  DESTINACAO_ITEM_META,
  formatDateBr,
  formatDateTimeBr,
  formatQtdSolicitacao,
  formatLoteOptionLabel,
  parseQtdSolicitacao,
  validateDispensacaoForm,
  validateMotivoObrigatorio,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";
import { gerarSolicitacaoPdf } from "../utils/kitDocumentosPdf";
import { PacienteDetalheCard } from "./PacienteSolicitacaoSection";

function calcularPrevisaoSaldoFracionado(lote, quantidadeInformada) {
  if (!lote || Number(lote.conteudoPorUnidade ?? 0) <= 0) return null;
  const qtd = parseQtdSolicitacao(quantidadeInformada);
  if (!Number.isFinite(qtd) || qtd <= 0) return null;
  const totalAtual = Number(lote.saldoTotalConteudo ?? 0);
  const un = lote.unidadeConteudo || "mL";
  if (qtd > totalAtual + 0.0001) {
    return {
      erro: true,
      texto: `Saldo insuficiente neste lote (disponível: ${formatQtdSolicitacao(totalAtual)} ${un}).`,
    };
  }
  const cap = Number(lote.conteudoPorUnidade);
  const aberto = Number(lote.conteudoAbertoAtual ?? 0);
  const fechados = Number(lote.quantidadeAtual ?? 0);
  let novoAberto;
  let novosFechados;
  if (qtd <= aberto + 0.0001) {
    novoAberto = Math.max(0, Number((aberto - qtd).toFixed(3)));
    novosFechados = fechados;
  } else {
    const restante = qtd - aberto;
    const abertosNecessarios = Math.ceil(restante / cap - 1e-9);
    novosFechados = Math.max(0, fechados - abertosNecessarios);
    novoAberto = Math.max(0, Number((abertosNecessarios * cap - restante).toFixed(3)));
  }
  const novoTotal = Math.max(0, Number((novosFechados * cap + novoAberto).toFixed(3)));
  const resumoAberto =
    novoAberto > 0 ? `${formatQtdSolicitacao(novoAberto)} ${un} aberto + ` : "";
  return {
    erro: false,
    texto: `Após dispensar ${formatQtdSolicitacao(qtd)} ${un}: restarão ${resumoAberto}${novosFechados} fechado(s) (total ${formatQtdSolicitacao(novoTotal)} ${un}).`,
  };
}

function SolicitacaoDetalheView({ solicitacaoId, role = "medico" }) {
  const router = useRouter();
  const isFarmaceutico = role === "farmaceutico";

  const [detalhe, setDetalhe] = useState(null);
  const [loading, setLoading] = useState(true);
  const [lotesPorProduto, setLotesPorProduto] = useState({});
  const [selecoesDispensacao, setSelecoesDispensacao] = useState({});
  const [obsFarmaceutico, setObsFarmaceutico] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  const [cancelarModal, setCancelarModal] = useState({ open: false, motivo: "", erro: "" });
  const [prorrogarModal, setProrrogarModal] = useState({ open: false, justificativa: "", erro: "" });
  const [prorrogarDevolucaoModal, setProrrogarDevolucaoModal] = useState({
    open: false,
    justificativa: "",
    erro: "",
  });
  const [regularizarModal, setRegularizarModal] = useState({
    open: false,
    observacao: "",
    erro: "",
  });
  const [entregaModal, setEntregaModal] = useState({ open: false, observacao: "" });
  const [recebimentoModal, setRecebimentoModal] = useState({ open: false, observacao: "" });

  const carregar = useCallback(async () => {
    if (!solicitacaoId) return;
    setLoading(true);
    try {
      const data = isFarmaceutico
        ? await buscarDetalheSolicitacaoFarmaceutico(solicitacaoId)
        : await buscarDetalheSolicitacaoMedico(solicitacaoId);
      setDetalhe(data);
      setObsFarmaceutico(data.observacoesFarmaceutico || "");

      const precisaCarregarLotes =
        isFarmaceutico &&
        ((!data.contingencia && data.status === "EM_ANALISE") ||
          (data.contingencia && !data.contingenciaRegularizada));

      if (precisaCarregarLotes) {
        const itens = data.itens || [];
        const produtoIdsUnicos = Array.from(new Set(itens.map((i) => i.produtoId)));
        const lotesEntries = await Promise.all(
          produtoIdsUnicos.map(async (prodId) => {
            const lotes = await listarLotesDisponiveisParaDispensacao(prodId).catch(() => []);
            return [prodId, Array.isArray(lotes) ? lotes : []];
          })
        );
        const mapaLotes = Object.fromEntries(lotesEntries);
        setLotesPorProduto(mapaLotes);

        const initSelecoes = {};
        itens.forEach((item) => {
          const restante = Number(item.quantidadeRestante ?? 0);
          if (restante > 0) {
            const lotesProd = mapaLotes[item.produtoId] || [];
            const primeiroLote = lotesProd[0];
            const saldoLote = primeiroLote
              ? Number(primeiroLote.saldoTotalConteudo ?? primeiroLote.quantidadeAtual ?? 0)
              : 0;
            initSelecoes[item.id] = {
              loteId: primeiroLote ? String(primeiroLote.loteId) : "",
              quantidade: primeiroLote ? String(Math.min(restante, saldoLote)) : "0",
              numeroReceituario: "",
            };
          }
        });
        setSelecoesDispensacao(initSelecoes);
      }
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar a solicitação."));
    } finally {
      setLoading(false);
    }
  }, [solicitacaoId, isFarmaceutico]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const handleIniciarAnalise = async () => {
    if (isSubmitting || !detalhe) return;
    setIsSubmitting(true);
    try {
      const atualizada = await iniciarAnaliseSolicitacao(detalhe.id, {
        observacoesFarmaceutico: obsFarmaceutico.trim() || null,
      });
      setDetalhe(atualizada);
      toast.success("Análise iniciada. Agora você pode selecionar os lotes e disponibilizar para retirada.");
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível iniciar a análise."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDispensar = async () => {
    if (isSubmitting || !detalhe) return;
    const { erros, dispensacoes } = validateDispensacaoForm(detalhe.itens, selecoesDispensacao);
    if (erros.length > 0) {
      toast.error(erros[0]);
      return;
    }

    setIsSubmitting(true);
    try {
      const atualizada = await dispensarItensSolicitacao(detalhe.id, {
        dispensacoes,
        observacoesFarmaceutico: obsFarmaceutico.trim() || null,
      });
      setDetalhe(atualizada);
      toast.success("Materiais dispensados e liberados para retirada.");
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível dispensar os itens."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleProrrogar = async (event) => {
    event.preventDefault();
    if (isSubmitting || !detalhe) return;
    const erro = validateMotivoObrigatorio(prorrogarModal.justificativa, "Justificativa");
    if (erro) {
      setProrrogarModal((p) => ({ ...p, erro }));
      return;
    }
    setIsSubmitting(true);
    try {
      const atualizada = await prorrogarRetiradaSolicitacao(detalhe.id, {
        justificativa: prorrogarModal.justificativa.trim(),
      });
      setDetalhe(atualizada);
      setProrrogarModal({ open: false, justificativa: "", erro: "" });
      toast.success("Prazo de retirada prorrogado por +4 dias úteis.");
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível prorrogar o prazo."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleConfirmarEntrega = async (event) => {
    event.preventDefault();
    if (isSubmitting || !detalhe) return;
    setIsSubmitting(true);
    try {
      const atualizada = await confirmarEntregaFarmaceutico(detalhe.id, {
        observacao: entregaModal.observacao.trim() || null,
      });
      setDetalhe(atualizada);
      setEntregaModal({ open: false, observacao: "" });
      toast.success(
        atualizada?.status === "AGUARDANDO_DEVOLUCAO_KIT"
          ? "Entrega confirmada. Kit aguardando devolução pós-procedimento."
          : "Entrega confirmada. Solicitação concluída."
      );
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível registrar a entrega."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleConfirmarRecebimento = async (event) => {
    event.preventDefault();
    if (isSubmitting || !detalhe) return;
    setIsSubmitting(true);
    try {
      const atualizada = await confirmarRecebimentoMedico(detalhe.id, {
        observacao: recebimentoModal.observacao.trim() || null,
      });
      setDetalhe(atualizada);
      setRecebimentoModal({ open: false, observacao: "" });
      toast.success(
        atualizada?.status === "AGUARDANDO_DEVOLUCAO_KIT"
          ? "Recebimento confirmado. Kit aguardando devolução pós-procedimento."
          : "Recebimento confirmado. Solicitação concluída."
      );
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível confirmar o recebimento."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleCancelar = async (event) => {
    event.preventDefault();
    if (isSubmitting || !detalhe) return;
    const erro = validateMotivoObrigatorio(cancelarModal.motivo, "Motivo do cancelamento");
    if (erro) {
      setCancelarModal((p) => ({ ...p, erro }));
      return;
    }
    setIsSubmitting(true);
    try {
      const atualizada = isFarmaceutico
        ? await cancelarSolicitacaoFarmaceutico(detalhe.id, {
            motivo: cancelarModal.motivo.trim(),
          })
        : await cancelarSolicitacaoMedico(detalhe.id, {
            motivo: cancelarModal.motivo.trim(),
          });
      setDetalhe(atualizada);
      setCancelarModal({ open: false, motivo: "", erro: "" });
      toast.success("Solicitação cancelada com sucesso.");
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível cancelar a solicitação."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleAutorizarUrgenciaKit = async () => {
    if (isSubmitting || !detalhe) return;
    setIsSubmitting(true);
    try {
      const atualizada = await autorizarUrgenciaKit(detalhe.id, {});
      setDetalhe(atualizada);
      toast.success("Urgência do kit cirúrgico autorizada.");
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível autorizar a urgência."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleProrrogarDevolucaoKit = async (event) => {
    event.preventDefault();
    if (isSubmitting || !detalhe) return;
    const erro = validateMotivoObrigatorio(
      prorrogarDevolucaoModal.justificativa,
      "Justificativa"
    );
    if (erro) {
      setProrrogarDevolucaoModal((p) => ({ ...p, erro }));
      return;
    }
    setIsSubmitting(true);
    try {
      const atualizada = await prorrogarDevolucaoKitSolicitacao(detalhe.id, {
        justificativa: prorrogarDevolucaoModal.justificativa.trim(),
      });
      setDetalhe(atualizada);
      setProrrogarDevolucaoModal({ open: false, justificativa: "", erro: "" });
      toast.success("Prazo excepcional de devolução do kit (+3 dias úteis) concedido.");
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível prorrogar a devolução do kit."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleRegularizarContingencia = async (event) => {
    event.preventDefault();
    if (isSubmitting || !detalhe) return;
    const erro = validateMotivoObrigatorio(
      regularizarModal.observacao,
      "Registro de comprovação"
    );
    if (erro) {
      setRegularizarModal((p) => ({ ...p, erro }));
      return;
    }

    const dispensacoes = [];
    for (const item of detalhe.itens || []) {
      const restante = Number(item.quantidadeRestante ?? 0);
      if (restante <= 0) continue;
      const sel = selecoesDispensacao[item.id];
      const qtd = sel ? parseQtdSolicitacao(sel.quantidade) : NaN;
      if (!sel || !sel.loteId || !Number.isFinite(qtd) || qtd <= 0) continue;
      const fracionavel = Boolean(item.fracionavel);
      if ((!fracionavel && !Number.isInteger(qtd)) || qtd > restante + 0.0001) {
        setRegularizarModal((p) => ({
          ...p,
          erro: `Quantidade inválida para dar baixa em ${item.produtoNome}.`,
        }));
        return;
      }
      if (item.exigeReceituario && !String(sel.numeroReceituario || "").trim()) {
        setRegularizarModal((p) => ({
          ...p,
          erro: `Informe o número do receituário para dar baixa em ${item.produtoNome}.`,
        }));
        return;
      }
      dispensacoes.push({
        itemSolicitacaoId: Number(item.id),
        loteId: Number(sel.loteId),
        quantidadeDispensada: qtd,
        numeroReceituario: String(sel.numeroReceituario || "").trim() || null,
      });
    }

    setIsSubmitting(true);
    try {
      const atualizada = await regularizarContingencia(detalhe.id, {
        observacao: regularizarModal.observacao.trim(),
        dispensacoes: dispensacoes.length > 0 ? dispensacoes : null,
      });
      setDetalhe(atualizada);
      setRegularizarModal({ open: false, observacao: "", erro: "" });
      toast.success("Contingência comprovada pela farmácia com sucesso.");
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível comprovar a contingência."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const voltarHref = isFarmaceutico
    ? "/sfar/farmaceutico/solicitacoes"
    : "/sfar/medico/solicitacoes";

  if (loading) {
    return (
      <div style={{ padding: 24, color: "var(--sfar-text-secondary)" }}>
        Carregando detalhes da solicitação...
      </div>
    );
  }

  if (!detalhe) {
    return (
      <div style={{ padding: 24 }}>
        <p>Solicitação não encontrada.</p>
        <SfarButton variant="secondary" icon="arrowLeft" onClick={() => router.push(voltarHref)}>
          Voltar à listagem
        </SfarButton>
      </div>
    );
  }

  const statusMeta = STATUS_SOLICITACAO_META[detalhe.status] || {
    label: detalhe.status,
    tone: "neutral",
    icon: "circleInfo",
  };
  const catMeta = CATEGORIA_SOLICITACAO_META[detalhe.categoria] || {
    label: detalhe.categoria,
    tone: "neutral",
    icon: "clipboardList",
  };

  const podeDispensarFarmaceutico =
    isFarmaceutico && !detalhe.contingencia && detalhe.status === "EM_ANALISE";
  const aguardandoAnaliseFarmaceutico =
    isFarmaceutico && !detalhe.contingencia && detalhe.status === "ABERTA";
  const aguardandoRetirada = ["DISPONIVEL_PARA_RETIRADA", "ATENDIDA_PARCIALMENTE"].includes(
    detalhe.status
  );
  const podeCancelarMedico =
    !isFarmaceutico && ["ABERTA", "EM_ANALISE"].includes(detalhe.status);
  const podeCancelarFarmaceutico =
    isFarmaceutico &&
    !["CONCLUIDA", "CANCELADA", "VENCIDA_NAO_RETIRADA"].includes(detalhe.status) &&
    !detalhe.entregueEm;

  const updateSelecao = (itemId, field, value) => {
    setSelecoesDispensacao((prev) => ({
      ...prev,
      [itemId]: { ...(prev[itemId] || {}), [field]: value },
    }));
  };

  return (
    <>
      <PageHeader
        icon="clipboardList"
        title={`Solicitação ${detalhe.numeroProtocolo}`}
        subtitle={`Aberta em ${formatDateTimeBr(detalhe.dataCriacao)} por ${detalhe.medicoNome}${
          detalhe.medicoCrmv ? ` (CRMV ${detalhe.medicoCrmv})` : ""
        }`}
        actions={
          <>
            <SfarButton
              variant="ghost"
              icon="arrowLeft"
              disabled={isSubmitting}
              onClick={() => router.push(voltarHref)}
            >
              Voltar
            </SfarButton>

            {isFarmaceutico && !detalhe.contingencia && detalhe.status === "ABERTA" && (
              <SfarButton
                variant="primary"
                icon="search"
                disabled={isSubmitting}
                onClick={handleIniciarAnalise}
              >
                Iniciar Análise
              </SfarButton>
            )}

            {isFarmaceutico && detalhe.podeProrrogarRetirada && (
              <SfarButton
                variant="secondary"
                icon="calendarPlus"
                disabled={isSubmitting}
                onClick={() => setProrrogarModal({ open: true, justificativa: "", erro: "" })}
              >
                Prorrogar (+4 dias úteis)
              </SfarButton>
            )}

            {isFarmaceutico && !detalhe.contingencia && aguardandoRetirada && !detalhe.entregueEm && (
              <SfarButton
                variant="primary"
                icon="check"
                disabled={isSubmitting}
                onClick={() => setEntregaModal({ open: true, observacao: "" })}
              >
                Confirmar Entrega ao Médico
              </SfarButton>
            )}

            {!isFarmaceutico &&
              !detalhe.contingencia &&
              !detalhe.confirmadoRecebimentoEm &&
              !detalhe.dataDevolucaoMedico &&
              detalhe.status !== "CONFERENCIA_KIT" &&
              !(detalhe.categoria === "KIT_CIRURGICO" && detalhe.status === "CONCLUIDA") &&
              (aguardandoRetirada ||
                (Boolean(detalhe.entregueEm) &&
                  ["CONCLUIDA", "AGUARDANDO_DEVOLUCAO_KIT"].includes(detalhe.status))) && (
              <SfarButton
                variant="primary"
                icon="check"
                disabled={isSubmitting}
                onClick={() => setRecebimentoModal({ open: true, observacao: "" })}
              >
                Confirmar Recebimento
              </SfarButton>
            )}

            {isFarmaceutico &&
              detalhe.status === "EM_ANALISE" &&
              detalhe.categoria === "KIT_CIRURGICO" &&
              detalhe.urgenciaKit &&
              !detalhe.urgenciaKitAutorizada && (
              <SfarButton
                variant="secondary"
                icon="bolt"
                disabled={isSubmitting}
                onClick={handleAutorizarUrgenciaKit}
              >
                Autorizar Urgência do Kit
              </SfarButton>
            )}

            {isFarmaceutico &&
              detalhe.contingencia &&
              !detalhe.contingenciaRegularizada &&
              !["CANCELADA", "VENCIDA_NAO_RETIRADA"].includes(detalhe.status) && (
              <SfarButton
                variant="primary"
                icon="check"
                disabled={isSubmitting}
                onClick={() => setRegularizarModal({ open: true, observacao: "", erro: "" })}
              >
                Comprovar Contingência
              </SfarButton>
            )}

            {isFarmaceutico && detalhe.status === "AGUARDANDO_DEVOLUCAO_KIT" && (
              <SfarButton
                variant="secondary"
                icon="calendarPlus"
                disabled={isSubmitting}
                onClick={() => setProrrogarDevolucaoModal({ open: true, justificativa: "", erro: "" })}
              >
                Prorrogar Devolução (+3 dias úteis)
              </SfarButton>
            )}

            {isFarmaceutico && ["AGUARDANDO_DEVOLUCAO_KIT", "CONFERENCIA_KIT"].includes(detalhe.status) && (
              <SfarButton
                variant="primary"
                icon="clipboardCheck"
                disabled={isSubmitting}
                onClick={() => router.push(`/sfar/farmaceutico/kits/${detalhe.id}/conferencia`)}
              >
                Conferir Devolução
              </SfarButton>
            )}

            {!isFarmaceutico && !detalhe.contingencia && detalhe.entregueEm && ["AGUARDANDO_DEVOLUCAO_KIT", "CONCLUIDA"].includes(detalhe.status) && (
              <SfarButton
                variant="primary"
                icon="rotateLeft"
                disabled={isSubmitting}
                onClick={() => router.push(`/sfar/medico/devolucao?solicitacaoId=${detalhe.id}`)}
              >
                Registrar Devolução
              </SfarButton>
            )}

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

            {(podeCancelarMedico || podeCancelarFarmaceutico) && (
              <SfarButton
                variant="danger"
                icon="ban"
                disabled={isSubmitting}
                onClick={() => setCancelarModal({ open: true, motivo: "", erro: "" })}
              >
                Cancelar Solicitação
              </SfarButton>
            )}
          </>
        }
      />

      {/* Faixa de status e alertas */}
      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 18 }}>
        <StatusBadge tone={statusMeta.tone} icon={statusMeta.icon}>
          {statusMeta.label}
        </StatusBadge>
        <StatusBadge tone={catMeta.tone} icon={catMeta.icon}>
          {catMeta.label}
        </StatusBadge>
        {detalhe.contingencia && !["CANCELADA", "VENCIDA_NAO_RETIRADA"].includes(detalhe.status) && (
          <StatusBadge
            tone={detalhe.contingenciaRegularizada ? "success" : "warning"}
            icon="warning"
          >
            {detalhe.contingenciaRegularizada
              ? "Contingência Comprovada pela Farmácia"
              : "Contingência — Aguardando Comprovação da Farmácia"}
          </StatusBadge>
        )}
        {detalhe.urgenciaKit && (
          <StatusBadge tone={detalhe.urgenciaKitAutorizada ? "success" : "warning"} icon="bolt">
            {detalhe.urgenciaKitAutorizada ? "Kit Urgência Autorizada" : "Kit Urgência (<24h)"}
          </StatusBadge>
        )}
        {detalhe.foraExpediente && (
          <StatusBadge tone="warning" icon="clock">
            Aberta fora do expediente
          </StatusBadge>
        )}
        {isFarmaceutico && detalhe.alertaReservaPessoal && (
          <StatusBadge tone="warning" icon="warning">
            Consumo acima da média histórica do médico
          </StatusBadge>
        )}
      </div>

      {/* Resumo da solicitação e paciente */}
      <div
        style={{
          backgroundColor: "#FFFFFF",
          border: "1px solid var(--sfar-border)",
          borderRadius: "var(--sfar-radius-md)",
          padding: 20,
          marginBottom: 20,
          boxShadow: "var(--sfar-shadow-sm)",
        }}
      >
        <div className={ui.formGrid}>
          <div>
            <div className={ui.formLabel}>Médico Solicitante</div>
            <div>
              {detalhe.medicoNome}
              {detalhe.medicoCrmv ? ` · CRMV ${detalhe.medicoCrmv}` : ""}
            </div>
          </div>

          <div>
            <div className={ui.formLabel}>Setor Solicitante</div>
            <div>{detalhe.setor || "Não informado"}</div>
          </div>

          <div>
            <div className={ui.formLabel}>Farmacêutico Responsável</div>
            <div>
              {detalhe.farmaceuticoNome
                ? `${detalhe.farmaceuticoNome} (${detalhe.farmaceuticoCrf})`
                : "Aguardando atendimento"}
            </div>
          </div>

          {detalhe.contingencia && detalhe.dataHoraOcorrencia && (
            <div>
              <div className={ui.formLabel}>Data/Hora da Ocorrência (Contingência)</div>
              <div>{formatDateTimeBr(detalhe.dataHoraOcorrencia)}</div>
            </div>
          )}

          <div className={ui.formGroupFull}>
            <div className={ui.formLabel} style={{ marginBottom: 6 }}>
              Dados do Paciente
            </div>
            <PacienteDetalheCard
              animal={detalhe.animal}
              pacienteAvulso={detalhe.pacienteAvulso}
              pacienteAvulsoDados={detalhe.pacienteAvulsoDados}
            />
          </div>

          <div>
            <div className={ui.formLabel}>Prazo Limite de Retirada</div>
            <div>
              {detalhe.dataLimiteRetirada
                ? formatDateTimeBr(detalhe.dataLimiteRetirada)
                : "Definido após liberação pela farmácia"}
              {detalhe.prorrogacoesRetirada > 0 && " (prorrogado)"}
            </div>
          </div>

          {detalhe.entregueEm && (
            <div>
              <div className={ui.formLabel}>Entregue pela Farmácia</div>
              <div>{formatDateTimeBr(detalhe.entregueEm)}</div>
            </div>
          )}

          {detalhe.confirmadoRecebimentoEm && (
            <div>
              <div className={ui.formLabel}>Recebimento Confirmado</div>
              <div>{formatDateTimeBr(detalhe.confirmadoRecebimentoEm)}</div>
            </div>
          )}

          {detalhe.dataProcedimento && (
            <div>
              <div className={ui.formLabel}>Data/Hora do Procedimento</div>
              <div>{formatDateTimeBr(detalhe.dataProcedimento)}</div>
            </div>
          )}

          {detalhe.prazoMontagem && (
            <div>
              <div className={ui.formLabel}>Prazo de Montagem do Kit</div>
              <div>{formatDateTimeBr(detalhe.prazoMontagem)}</div>
            </div>
          )}

          {detalhe.dataLimiteDevolucaoKit && (
            <div>
              <div className={ui.formLabel}>Prazo Limite de Devolução do Kit</div>
              <div>{formatDateTimeBr(detalhe.dataLimiteDevolucaoKit)}</div>
            </div>
          )}

          {detalhe.contingencia && (
            <div className={ui.formGroupFull}>
              <div className={ui.formLabel}>Regime de Contingência</div>
              <div>
                <strong>{detalhe.motivoContingencia || "Contingência"}:</strong>{" "}
                {detalhe.justificativaContingencia}
                {detalhe.prazoRegularizacaoContingencia && (
                  <span> · Prazo regularização: {formatDateTimeBr(detalhe.prazoRegularizacaoContingencia)}</span>
                )}
                {detalhe.contingenciaRegularizada && (
                  <span>
                    {" "}
                    · Regularizada em {formatDateTimeBr(detalhe.contingenciaRegularizadaEm)} (
                    {detalhe.observacaoRegularizacao})
                  </span>
                )}
              </div>
            </div>
          )}

          {detalhe.observacoesMedico && (
            <div className={ui.formGroupFull}>
              <div className={ui.formLabel}>Observações do Médico</div>
              <div>{detalhe.observacoesMedico}</div>
            </div>
          )}

          {detalhe.justificativaReservaPessoal && (
            <div className={ui.formGroupFull}>
              <div className={ui.formLabel}>Justificativa Técnica de Volume</div>
              <div>{detalhe.justificativaReservaPessoal}</div>
            </div>
          )}

          {detalhe.justificativaForaExpediente && (
            <div className={ui.formGroupFull}>
              <div className={ui.formLabel}>Justificativa Fora do Expediente</div>
              <div>{detalhe.justificativaForaExpediente}</div>
            </div>
          )}

          {detalhe.observacoesFarmaceutico && !podeDispensarFarmaceutico && (
            <div className={ui.formGroupFull}>
              <div className={ui.formLabel}>Observações do Farmacêutico</div>
              <div>{detalhe.observacoesFarmaceutico}</div>
            </div>
          )}

          {detalhe.motivoCancelamento && (
            <div className={ui.formGroupFull}>
              <div className={ui.formLabel}>Motivo do Cancelamento</div>
              <div style={{ color: "var(--sfar-danger-text)" }}>{detalhe.motivoCancelamento}</div>
            </div>
          )}
        </div>
      </div>

      {/* Itens e Dispensação */}
      <div
        style={{
          backgroundColor: "#FFFFFF",
          border: "1px solid var(--sfar-border)",
          borderRadius: "var(--sfar-radius-md)",
          padding: 20,
          marginBottom: 20,
          boxShadow: "var(--sfar-shadow-sm)",
        }}
      >
        <h2 style={{ margin: "0 0 14px", fontSize: 16, fontWeight: 700 }}>
          Itens da Solicitação
        </h2>

        {aguardandoAnaliseFarmaceutico && (
          <div
            style={{
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              gap: 12,
              flexWrap: "wrap",
              padding: "12px 16px",
              borderRadius: "var(--sfar-radius-sm)",
              background: "#FFFBEB",
              border: "1px solid #FDE68A",
              color: "#92400E",
              marginBottom: 16,
              fontSize: 13.5,
            }}
          >
            <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
              <SfarIcon name="circleInfo" size={16} />
              <span>
                Clique em <strong>Iniciar Análise</strong> antes de selecionar os lotes e disponibilizar para retirada.
              </span>
            </div>
            <SfarButton
              size="sm"
              variant="primary"
              icon="search"
              disabled={isSubmitting}
              onClick={handleIniciarAnalise}
            >
              Iniciar Análise Agora
            </SfarButton>
          </div>
        )}

        <div className={ui.tableScroll}>
          <table className={ui.table}>
            <thead>
              <tr>
                <th>Produto</th>
                <th>Solicitado</th>
                <th>Dispensado</th>
                {isFarmaceutico && <th>Estoque / Média</th>}
                {podeDispensarFarmaceutico && <th>Dispensação por Lote (FEFO)</th>}
              </tr>
            </thead>
            <tbody>
              {(detalhe.itens || []).map((item) => {
                const lotesProd = lotesPorProduto[item.produtoId] || [];
                const sel = selecoesDispensacao[item.id] || {
                  loteId: "",
                  quantidade: "",
                  numeroReceituario: "",
                };
                const loteSelecionado = lotesProd.find((l) => String(l.loteId) === String(sel.loteId));
                const previsaoFracionada = calcularPrevisaoSaldoFracionado(loteSelecionado, sel.quantidade);
                return (
                  <tr key={item.id}>
                    <td>
                      <div style={{ fontWeight: 600 }}>{item.produtoNome}</div>
                      <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                        {item.produtoCodigo} · {item.unidadeMedida}
                        {item.fracionavel && item.conteudoPorUnidade
                          ? ` · fracionado (emb. ${formatQtdSolicitacao(item.conteudoPorUnidade)} ${item.unidadeConteudo || "mL"})`
                          : ""}
                        {item.controleEspecial ? " · Controle especial" : ""}
                        {item.exigeReceituario ? " · Exige receituário" : ""}
                      </div>
                      {item.observacao && (
                        <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)", marginTop: 2 }}>
                          Obs.: {item.observacao}
                        </div>
                      )}
                      {item.dispensacoes && item.dispensacoes.length > 0 && (
                        <div style={{ marginTop: 6, fontSize: 12, color: "var(--sfar-text-secondary)" }}>
                          {item.dispensacoes.map((d) => (
                            <div key={d.id}>
                              Lote <strong>{d.numeroLote}</strong> (val. {formatDateBr(d.dataValidade)}
                              {d.conteudoPorUnidadeLote
                                ? ` · emb. ${formatQtdSolicitacao(d.conteudoPorUnidadeLote)} ${d.unidadeConteudoLote || "mL"}`
                                : ""}
                              ): {formatQtdSolicitacao(d.quantidadeDispensada)} {item.unidadeMedida}
                              {d.numeroReceituario ? ` · Receituário: ${d.numeroReceituario}` : ""}
                              {d.estornada ? " · [Estornada]" : ""}
                            </div>
                          ))}
                        </div>
                      )}
                    </td>
                    <td>
                      <strong>{formatQtdSolicitacao(item.quantidadeSolicitada)}</strong> {item.unidadeMedida}
                    </td>
                    <td>
                      <strong>{formatQtdSolicitacao(item.quantidadeDispensada)}</strong> {item.unidadeMedida}
                    </td>
                    {isFarmaceutico && (
                      <td>
                        <div>
                          Saldo: <strong>{formatQtdSolicitacao(item.saldoDisponivelEstoque ?? 0)}</strong>{" "}
                          {item.unidadeMedida}
                        </div>
                        {item.mediaHistoricaMedico != null && (
                          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
                            Média médico (90d): {formatQtdSolicitacao(item.mediaHistoricaMedico)}
                          </div>
                        )}
                        {item.acimaMediaHistorica && (
                          <StatusBadge tone="warning" icon="warning">
                            Acima da média
                          </StatusBadge>
                        )}
                      </td>
                    )}
                    {podeDispensarFarmaceutico && (
                      <td>
                        {Number(item.quantidadeRestante ?? 0) <= 0 ? (
                          <StatusBadge tone="success" icon="circleCheck">
                            Atendido
                          </StatusBadge>
                        ) : lotesProd.length === 0 ? (
                          <StatusBadge tone="danger" icon="warning">
                            Sem lote disponível
                          </StatusBadge>
                        ) : (
                          <div style={{ display: "flex", flexDirection: "column", gap: 8, minWidth: 260 }}>
                            <select
                              className={ui.formControl}
                              value={sel.loteId}
                              onChange={(e) => updateSelecao(item.id, "loteId", e.target.value)}
                              disabled={isSubmitting}
                              aria-label={`Lote para ${item.produtoNome}`}
                            >
                              <option value="">Selecione o lote...</option>
                              {lotesProd.map((l) => (
                                <option key={l.loteId} value={l.loteId}>
                                  {formatLoteOptionLabel(l)}
                                </option>
                              ))}
                            </select>

                            <div style={{ display: "flex", gap: 8 }}>
                              <input
                                type="number"
                                min="0"
                                max={item.quantidadeRestante}
                                step={item.fracionavel ? "any" : "1"}
                                className={ui.formControl}
                                style={{ width: 110 }}
                                value={sel.quantidade}
                                onChange={(e) => updateSelecao(item.id, "quantidade", e.target.value)}
                                disabled={isSubmitting}
                                placeholder={item.fracionavel ? `Qtd (${item.unidadeMedida})` : "Qtd."}
                                aria-label={`Quantidade a dispensar de ${item.produtoNome}`}
                              />
                              {item.exigeReceituario && (
                                <input
                                  type="text"
                                  className={ui.formControl}
                                  value={sel.numeroReceituario}
                                  onChange={(e) =>
                                    updateSelecao(item.id, "numeroReceituario", e.target.value)
                                  }
                                  disabled={isSubmitting}
                                  placeholder="Nº Receituário *"
                                  aria-label={`Número do receituário para ${item.produtoNome}`}
                                />
                              )}
                            </div>
                            {previsaoFracionada && (
                              <div
                                style={{
                                  fontSize: 11.5,
                                  color: previsaoFracionada.erro ? "#B91C1C" : "#1F4734",
                                  background: previsaoFracionada.erro ? "#FEF2F2" : "#EEF8F3",
                                  border: `1px solid ${previsaoFracionada.erro ? "#FECACA" : "#BFE0CF"}`,
                                  borderRadius: 6,
                                  padding: "4px 8px",
                                }}
                              >
                                {previsaoFracionada.texto}
                              </div>
                            )}
                          </div>
                        )}
                      </td>
                    )}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>

        {podeDispensarFarmaceutico && (
          <div style={{ marginTop: 18 }}>
            <div className={ui.formGroup} style={{ marginBottom: 14 }}>
              <label className={ui.formLabel} htmlFor="obs-farma-disp">
                Observações do Farmacêutico
              </label>
              <textarea
                id="obs-farma-disp"
                className={`${ui.formControl} ${ui.formTextarea}`}
                value={obsFarmaceutico}
                onChange={(e) => setObsFarmaceutico(e.target.value)}
                placeholder="Orientações de retirada, justificativa de atendimento parcial ou observações técnicas..."
                disabled={isSubmitting}
              />
            </div>

            <div style={{ display: "flex", justifyContent: "flex-end", gap: 10, flexWrap: "wrap" }}>
              <SfarButton
                variant="primary"
                icon="boxOpen"
                disabled={isSubmitting}
                onClick={handleDispensar}
              >
                {isSubmitting ? "Dispensando..." : "Disponibilizar Retirada"}
              </SfarButton>
            </div>
          </div>
        )}
      </div>

      {/* Conferência de Devolução registrada */}
      {(detalhe.conferenciasDevolucao || []).length > 0 && (
        <div
          style={{
            backgroundColor: "#FFFFFF",
            border: "1px solid var(--sfar-border)",
            borderRadius: "var(--sfar-radius-md)",
            padding: 20,
            marginBottom: 20,
            boxShadow: "var(--sfar-shadow-sm)",
          }}
        >
          <h2 style={{ margin: "0 0 14px", fontSize: 16, fontWeight: 700 }}>
            Conferência de Devolução
          </h2>
          <div className={ui.tableScroll}>
            <table className={ui.table}>
              <thead>
                <tr>
                  <th>Produto / Lote</th>
                  <th>Destinação</th>
                  <th>Qtd.</th>
                  <th>Detalhes</th>
                  <th>Prazo</th>
                </tr>
              </thead>
              <tbody>
                {detalhe.conferenciasDevolucao.map((c) => {
                  const destMeta = DESTINACAO_ITEM_META[c.destinacao] || {
                    label: c.destinacao,
                    tone: "neutral",
                  };
                  return (
                    <tr key={c.id}>
                      <td>
                        <strong>{c.produtoNome}</strong>
                        <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                          Lote {c.numeroLote} · Val.: {formatDateBr(c.dataValidade)}
                        </div>
                      </td>
                      <td>
                        <StatusBadge tone={destMeta.tone}>{destMeta.label}</StatusBadge>
                      </td>
                      <td>
                        <strong>{formatQtdSolicitacao(c.quantidade)}</strong>{" "}
                        {c.unidadeMedida || ""}
                      </td>
                      <td style={{ fontSize: 12.5 }}>
                        {c.numeroReceituario && <div>Receituário: {c.numeroReceituario}</div>}
                        {c.justificativa && <div>Justificativa: {c.justificativa}</div>}
                        {c.reintegradoAoEstoque && (
                          <div style={{ color: "var(--sfar-primary)" }}>Reintegrado ao lote</div>
                        )}
                      </td>
                      <td>
                        <StatusBadge tone={c.regularizadoNoPrazo ? "success" : "warning"}>
                          {c.regularizadoNoPrazo ? "No prazo" : "Fora do prazo"}
                        </StatusBadge>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Histórico / Timeline */}
      <div
        style={{
          backgroundColor: "#FFFFFF",
          border: "1px solid var(--sfar-border)",
          borderRadius: "var(--sfar-radius-md)",
          padding: 20,
          boxShadow: "var(--sfar-shadow-sm)",
        }}
      >
        <h2 style={{ margin: "0 0 14px", fontSize: 16, fontWeight: 700 }}>
          Histórico de Movimentações da Solicitação
        </h2>

        <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          {(detalhe.historico || []).map((evento) => {
            const evMeta = STATUS_SOLICITACAO_META[evento.statusNovo] || {
              label: evento.statusNovo,
              tone: "neutral",
              icon: "circleInfo",
            };
            return (
              <div
                key={evento.id}
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "flex-start",
                  gap: 12,
                  padding: "12px 14px",
                  borderRadius: "var(--sfar-radius-sm)",
                  border: "1px solid var(--sfar-border)",
                  backgroundColor: "var(--sfar-bg-subtle)",
                }}
              >
                <div>
                  <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
                    <StatusBadge tone={evMeta.tone} icon={evMeta.icon}>
                      {evMeta.label}
                    </StatusBadge>
                    <strong style={{ fontSize: 13 }}>{evento.usuarioNome}</strong>
                  </div>
                  <div style={{ fontSize: 13, color: "var(--sfar-text-primary)", marginTop: 6 }}>
                    {evento.descricao}
                  </div>
                </div>
                <span style={{ fontSize: 12, color: "var(--sfar-text-muted)", whiteSpace: "nowrap" }}>
                  {formatDateTimeBr(evento.dataHora)}
                </span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Modal Cancelamento */}
      {cancelarModal.open && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="ban" size={18} />
                <h2 className={ui.modalTitle}>Cancelar Solicitação</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                disabled={isSubmitting}
                onClick={() => setCancelarModal({ open: false, motivo: "", erro: "" })}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleCancelar} noValidate>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  Confirma o cancelamento da solicitação <strong>{detalhe.numeroProtocolo}</strong>?
                  {isFarmaceutico && aguardandoRetirada && (
                    <> Os itens já dispensados serão estornados automaticamente ao estoque.</>
                  )}
                </p>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="cancel-motivo">
                    Motivação <span className={ui.requiredMark}>*</span>
                  </label>
                  <textarea
                    id="cancel-motivo"
                    className={`${ui.formControl} ${ui.formTextarea} ${
                      cancelarModal.erro ? ui.formControlError : ""
                    }`}
                    value={cancelarModal.motivo}
                    onChange={(e) =>
                      setCancelarModal((p) => ({ ...p, motivo: e.target.value, erro: "" }))
                    }
                    placeholder="Informe o motivo do cancelamento..."
                    disabled={isSubmitting}
                  />
                  {cancelarModal.erro && (
                    <span className={ui.formErrorText}>{cancelarModal.erro}</span>
                  )}
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  disabled={isSubmitting}
                  onClick={() => setCancelarModal({ open: false, motivo: "", erro: "" })}
                >
                  Voltar
                </SfarButton>
                <SfarButton type="submit" variant="dangerSolid" icon="ban" disabled={isSubmitting}>
                  {isSubmitting ? "Cancelando..." : "Cancelar Solicitação"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Prorrogar (+4 dias úteis) */}
      {prorrogarModal.open && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="calendarPlus" size={18} />
                <h2 className={ui.modalTitle}>Prorrogar Prazo de Retirada (+4 dias úteis)</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                disabled={isSubmitting}
                onClick={() => setProrrogarModal({ open: false, justificativa: "", erro: "" })}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleProrrogar} noValidate>
              <div className={ui.modalBody}>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="prorrog-just">
                    Justificativa da Prorrogação <span className={ui.requiredMark}>*</span>
                  </label>
                  <textarea
                    id="prorrog-just"
                    className={`${ui.formControl} ${ui.formTextarea} ${
                      prorrogarModal.erro ? ui.formControlError : ""
                    }`}
                    value={prorrogarModal.justificativa}
                    onChange={(e) =>
                      setProrrogarModal((p) => ({ ...p, justificativa: e.target.value, erro: "" }))
                    }
                    placeholder="Informe o motivo da prorrogação excepcional..."
                    disabled={isSubmitting}
                  />
                  {prorrogarModal.erro && (
                    <span className={ui.formErrorText}>{prorrogarModal.erro}</span>
                  )}
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  disabled={isSubmitting}
                  onClick={() => setProrrogarModal({ open: false, justificativa: "", erro: "" })}
                >
                  Cancelar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Prorrogando..." : "Confirmar Prorrogação"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Confirmar Entrega (Farmacêutico) */}
      {entregaModal.open && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="check" size={18} />
                <h2 className={ui.modalTitle}>Confirmar Entrega ao Médico</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                disabled={isSubmitting}
                onClick={() => setEntregaModal({ open: false, observacao: "" })}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleConfirmarEntrega}>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  Confirma a entrega física dos itens da solicitação{" "}
                  <strong>{detalhe.numeroProtocolo}</strong> para{" "}
                  <strong>{detalhe.medicoNome}</strong>?
                </p>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="entrega-obs">
                    Observação / Identificação (opcional)
                  </label>
                  <input
                    id="entrega-obs"
                    type="text"
                    className={ui.formControl}
                    value={entregaModal.observacao}
                    onChange={(e) =>
                      setEntregaModal((p) => ({ ...p, observacao: e.target.value }))
                    }
                    placeholder="Ex.: Retirado no balcão pelo solicitante"
                    disabled={isSubmitting}
                  />
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  disabled={isSubmitting}
                  onClick={() => setEntregaModal({ open: false, observacao: "" })}
                >
                  Voltar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Registrando..." : "Confirmar Entrega"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Comprovar Contingência (Farmacêutico) */}
      {regularizarModal.open && isFarmaceutico && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog} style={{ maxWidth: 680 }}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="check" size={18} />
                <h2 className={ui.modalTitle}>Comprovar Contingência (Farmácia)</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                disabled={isSubmitting}
                onClick={() => setRegularizarModal({ open: false, observacao: "", erro: "" })}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleRegularizarContingencia}>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0, fontSize: 13.5, color: "var(--sfar-text-secondary)" }}>
                  Confirme a veracidade do atendimento retroativo e, se necessário, selecione os lotes
                  utilizados para dar baixa imediata no estoque.
                </p>

                {(detalhe.itens || []).some((i) => i.quantidadeRestante > 0) && (
                  <div style={{ marginBottom: 16 }}>
                    <div className={ui.formLabel} style={{ marginBottom: 8 }}>
                      Baixa Retroativa de Lotes (opcional)
                    </div>
                    <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
                      {(detalhe.itens || [])
                        .filter((i) => i.quantidadeRestante > 0)
                        .map((item) => {
                          const lotesProd = lotesPorProduto[item.produtoId] || [];
                          const sel = selecoesDispensacao[item.id] || {
                            loteId: "",
                            quantidade: String(item.quantidadeRestante),
                            numeroReceituario: "",
                          };
                          return (
                            <div
                              key={item.id}
                              style={{
                                padding: 10,
                                borderRadius: 8,
                                border: "1px solid var(--sfar-border)",
                                background: "var(--sfar-bg-subtle)",
                              }}
                            >
                              <div style={{ fontWeight: 600, fontSize: 13, marginBottom: 6 }}>
                                {item.produtoNome} ({formatQtdSolicitacao(item.quantidadeRestante)}{" "}
                                {item.unidadeMedida})
                              </div>
                              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                                <select
                                  className={ui.formControl}
                                  style={{ flex: 2, minWidth: 200 }}
                                  value={sel.loteId}
                                  onChange={(e) => updateSelecao(item.id, "loteId", e.target.value)}
                                  disabled={isSubmitting}
                                >
                                  <option value="">Não dar baixa de lote agora</option>
                                  {lotesProd.map((l) => (
                                    <option key={l.loteId} value={l.loteId}>
                                      {formatLoteOptionLabel(l)}
                                    </option>
                                  ))}
                                </select>
                                <input
                                  type="number"
                                  min="0"
                                  max={item.quantidadeRestante}
                                  step={item.fracionavel ? "any" : "1"}
                                  className={ui.formControl}
                                  style={{ width: 95 }}
                                  value={sel.quantidade}
                                  onChange={(e) => updateSelecao(item.id, "quantidade", e.target.value)}
                                  disabled={isSubmitting || !sel.loteId}
                                  placeholder="Qtd."
                                />
                                {item.exigeReceituario && (
                                  <input
                                    type="text"
                                    className={ui.formControl}
                                    style={{ flex: 1, minWidth: 140 }}
                                    value={sel.numeroReceituario}
                                    onChange={(e) =>
                                      updateSelecao(item.id, "numeroReceituario", e.target.value)
                                    }
                                    disabled={isSubmitting || !sel.loteId}
                                    placeholder="Nº Receituário *"
                                  />
                                )}
                              </div>
                            </div>
                          );
                        })}
                    </div>
                  </div>
                )}

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="reg-obs">
                    Registro / Observação de Comprovação <span className={ui.requiredMark}>*</span>
                  </label>
                  <textarea
                    id="reg-obs"
                    rows={3}
                    className={`${ui.formControl} ${ui.formTextarea}`}
                    value={regularizarModal.observacao}
                    onChange={(e) =>
                      setRegularizarModal((p) => ({ ...p, observacao: e.target.value, erro: "" }))
                    }
                    placeholder="Ex.: Conferido com o livro físico / prescrição apresentada e baixa confirmada..."
                    disabled={isSubmitting}
                  />
                  {regularizarModal.erro && (
                    <span className={ui.formErrorText}>{regularizarModal.erro}</span>
                  )}
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  disabled={isSubmitting}
                  onClick={() => setRegularizarModal({ open: false, observacao: "", erro: "" })}
                >
                  Voltar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Comprovando..." : "Confirmar Comprovação"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Prorrogar Devolução de Kit (+3 dias úteis) */}
      {prorrogarDevolucaoModal.open && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="calendarPlus" size={18} />
                <h2 className={ui.modalTitle}>Prazo Excepcional de Devolução (+3 dias úteis)</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                disabled={isSubmitting}
                onClick={() => setProrrogarDevolucaoModal({ open: false, justificativa: "", erro: "" })}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleProrrogarDevolucaoKit}>
              <div className={ui.modalBody}>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="prorrog-dev-just">
                    Justificativa <span className={ui.requiredMark}>*</span>
                  </label>
                  <textarea
                    id="prorrog-dev-just"
                    rows={3}
                    className={`${ui.formControl} ${ui.formTextarea}`}
                    value={prorrogarDevolucaoModal.justificativa}
                    onChange={(e) =>
                      setProrrogarDevolucaoModal((p) => ({
                        ...p,
                        justificativa: e.target.value,
                        erro: "",
                      }))
                    }
                    placeholder="Motivo para estender o prazo de devolução do kit cirúrgico..."
                    disabled={isSubmitting}
                  />
                  {prorrogarDevolucaoModal.erro && (
                    <span className={ui.formErrorText}>{prorrogarDevolucaoModal.erro}</span>
                  )}
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  disabled={isSubmitting}
                  onClick={() => setProrrogarDevolucaoModal({ open: false, justificativa: "", erro: "" })}
                >
                  Voltar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="calendarPlus" disabled={isSubmitting}>
                  {isSubmitting ? "Prorrogando..." : "Conceder +3 Dias Úteis"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Confirmar Recebimento (Médico) */}
      {recebimentoModal.open && (
        <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
          <div className={ui.modalDialog}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="circleCheck" size={18} />
                <h2 className={ui.modalTitle}>Confirmar Recebimento dos Materiais</h2>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                disabled={isSubmitting}
                onClick={() => setRecebimentoModal({ open: false, observacao: "" })}
                aria-label="Fechar modal"
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleConfirmarRecebimento}>
              <div className={ui.modalBody}>
                <p style={{ marginTop: 0 }}>
                  Ao confirmar o recebimento, a solicitação{" "}
                  <strong>{detalhe.numeroProtocolo}</strong> será marcada como{" "}
                  <strong>
                    {detalhe.categoria === "KIT_CIRURGICO"
                      ? "Aguardando Devolução de Kit"
                      : "Concluída"}
                  </strong>
                  .
                </p>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="receb-obs">
                    Observação (opcional)
                  </label>
                  <input
                    id="receb-obs"
                    type="text"
                    className={ui.formControl}
                    value={recebimentoModal.observacao}
                    onChange={(e) =>
                      setRecebimentoModal((p) => ({ ...p, observacao: e.target.value }))
                    }
                    placeholder="Ex.: Itens conferidos e recebidos"
                    disabled={isSubmitting}
                  />
                </div>
              </div>
              <div className={ui.modalFooter}>
                <SfarButton
                  variant="ghost"
                  disabled={isSubmitting}
                  onClick={() => setRecebimentoModal({ open: false, observacao: "" })}
                >
                  Voltar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Confirmando..." : "Confirmar Recebimento"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}
    </>
  );
}

export default SolicitacaoDetalheView;
