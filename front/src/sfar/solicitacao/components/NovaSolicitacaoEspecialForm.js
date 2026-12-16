import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
import {
  obterStatusExpediente,
  pesquisarAnimaisSfar,
  listarMedicosSfar,
  consultarRestricoesMedico,
  consultarRestricoesPorMedico,
  listarModelosKit,
  buscarUltimaSolicitacaoParaRepetir,
  abrirSolicitacaoControlados,
  abrirSolicitacaoContingencia,
  abrirKitCirurgico,
} from "../services/solicitacaoService";
import {
  MOTIVOS_CONTINGENCIA,
  SETORES_HVU,
  OUTRO_SETOR_VALUE,
  resolverSetorFinal,
  formatDateTimeBr,
  getDataLocalInput,
  validateNovaSolicitacaoForm,
  validateContingenciaForm,
  validateKitCirurgicoForm,
  buildAbrirSolicitacaoGeralPayload,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";
import dashStyles from "../../shared/components/SfarDashboard.module.css";

const MODO_META = {
  controlados: {
    icon: "shield",
    title: "Requisição de Medicamentos Controlados",
    subtitle: "Solicite medicamentos sujeitos a controle especial e registro de receituário.",
    categoriaRepetir: "MEDICAMENTOS_CONTROLADOS",
    submitLabel: "Enviar Requisição de Controlados",
  },
  contingencia: {
    icon: "warning",
    title: "Solicitação em Contingência",
    subtitle: "Atendimento imediato em urgência assistencial com regularização obrigatória em até 48 horas úteis.",
    categoriaRepetir: null,
    submitLabel: "Enviar Solicitação em Contingência",
  },
  kit: {
    icon: "kitMedical",
    title: "Solicitação de Kit Cirúrgico",
    subtitle: "Monte uma lista personalizada ou utilize um modelo básico com 24 horas de antecedência.",
    categoriaRepetir: "KIT_CIRURGICO",
    submitLabel: "Enviar Solicitação de Kit Cirúrgico",
  },
};

function NovaSolicitacaoEspecialForm({ modo = "controlados", role = "medico", usuario }) {
  const router = useRouter();
  const meta = MODO_META[modo] || MODO_META.controlados;
  const isFarmaceutico = role === "farmaceutico";
  const isControlados = modo === "controlados";
  const isContingencia = modo === "contingencia";
  const isKit = modo === "kit";

  const [expediente, setExpediente] = useState(null);
  const [restricoes, setRestricoes] = useState(null);
  const [medicosOpcoes, setMedicosOpcoes] = useState([]);
  const [medicoSelecionadoId, setMedicoSelecionadoId] = useState("");
  const [produtosOpcoes, setProdutosOpcoes] = useState([]);
  const [modelosKit, setModelosKit] = useState([]);
  const [buscaProduto, setBuscaProduto] = useState("");

  const [buscaAnimal, setBuscaAnimal] = useState("");
  const [animaisEncontrados, setAnimaisEncontrados] = useState([]);
  const [animalSelecionado, setAnimalSelecionado] = useState(null);
  const [pacienteAvulso, setPacienteAvulso] = useState("");
  const [buscandoAnimais, setBuscandoAnimais] = useState(false);

  const [setorSelecionado, setSetorSelecionado] = useState(isKit ? "Centro Cirúrgico" : "");
  const [setorOutro, setSetorOutro] = useState("");
  const [itens, setItens] = useState([]);
  const [observacoesMedico, setObservacoesMedico] = useState("");
  const [justificativaForaExpediente, setJustificativaForaExpediente] = useState("");
  const [justificativaReservaPessoal, setJustificativaReservaPessoal] = useState("");

  // Campos de contingência
  const [motivoContingencia, setMotivoContingencia] = useState(MOTIVOS_CONTINGENCIA[0]);
  const [justificativaContingencia, setJustificativaContingencia] = useState("");

  // Campos de kit cirúrgico
  const [dataProcedimento, setDataProcedimento] = useState(() => getDataLocalInput(2));
  const [horaProcedimento, setHoraProcedimento] = useState("09:00");
  const [urgenciaKit, setUrgenciaKit] = useState(false);
  const [justificativaUrgenciaKit, setJustificativaUrgenciaKit] = useState("");

  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [repetindo, setRepetindo] = useState(false);

  useEffect(() => {
    let active = true;
    async function init() {
      try {
        const [expData, prodData, restrData, modelosData, medicosData] = await Promise.all([
          obterStatusExpediente().catch(() => null),
          listarOpcoesProdutos().catch(() => []),
          isFarmaceutico ? Promise.resolve(null) : consultarRestricoesMedico().catch(() => null),
          isKit ? listarModelosKit(true).catch(() => []) : Promise.resolve([]),
          isFarmaceutico ? listarMedicosSfar().catch(() => []) : Promise.resolve([]),
        ]);
        if (!active) return;
        setExpediente(expData);
        setRestricoes(restrData);
        const lista = Array.isArray(prodData) ? prodData : [];
        setProdutosOpcoes(isControlados ? lista.filter((p) => p.controleEspecial) : lista);
        setModelosKit(Array.isArray(modelosData) ? modelosData : []);
        setMedicosOpcoes(Array.isArray(medicosData) ? medicosData : []);
      } catch {
        // Silencioso
      }
    }
    init();
    return () => {
      active = false;
    };
  }, [isControlados, isKit, isFarmaceutico]);

  useEffect(() => {
    if (!isFarmaceutico || !isContingencia) return;
    if (!medicoSelecionadoId) {
      setRestricoes(null);
      return;
    }
    let active = true;
    consultarRestricoesPorMedico(medicoSelecionadoId)
      .then((data) => {
        if (active) setRestricoes(data);
      })
      .catch(() => {
        if (active) setRestricoes(null);
      });
    return () => {
      active = false;
    };
  }, [isFarmaceutico, isContingencia, medicoSelecionadoId]);

  const bloqueadoPorSuspensao = Boolean(
    (isContingencia && restricoes?.suspensoContingencia) ||
      (isKit && restricoes?.suspensoKitCirurgico)
  );

  const exigeUrgenciaKit = useMemo(() => {
    if (!isKit || !dataProcedimento || !horaProcedimento) return false;
    const [ano, mes, dia] = dataProcedimento.split("-").map(Number);
    const [hora, min] = horaProcedimento.split(":").map(Number);
    const alvo = new Date(ano, mes - 1, dia, hora, min, 0);
    const diffHoras = (alvo.getTime() - Date.now()) / (1000 * 60 * 60);
    return diffHoras > 0 && diffHoras < 24;
  }, [isKit, dataProcedimento, horaProcedimento]);

  const produtosFiltrados = useMemo(() => {
    const q = buscaProduto.trim().toLowerCase();
    const selecionados = new Set(itens.map((i) => Number(i.produtoId)));
    return produtosOpcoes
      .filter((p) => !selecionados.has(Number(p.id)))
      .filter((p) => {
        if (!q) return true;
        return (
          String(p.nome || "").toLowerCase().includes(q) ||
          String(p.codigo || "").toLowerCase().includes(q)
        );
      })
      .slice(0, 12);
  }, [produtosOpcoes, buscaProduto, itens]);

  const handleBuscarAnimais = async () => {
    setBuscandoAnimais(true);
    try {
      const lista = await pesquisarAnimaisSfar(buscaAnimal);
      setAnimaisEncontrados(Array.isArray(lista) ? lista : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível pesquisar pacientes."));
    } finally {
      setBuscandoAnimais(false);
    }
  };

  const handleAdicionarProduto = (produto) => {
    setItens((prev) => [
      ...prev,
      {
        produtoId: produto.id,
        codigo: produto.codigo,
        nome: produto.nome,
        unidadeMedida: produto.unidadeMedida,
        controleEspecial: Boolean(produto.controleEspecial),
        exigeReceituario: Boolean(produto.exigeReceituario),
        quantidadeSolicitada: 1,
        observacao: "",
      },
    ]);
    setErrors((prev) => ({ ...prev, itens: undefined }));
  };

  const handleAplicarModeloKit = (modelo) => {
    if (!modelo || !Array.isArray(modelo.itens) || modelo.itens.length === 0) return;
    setItens(
      modelo.itens.map((item) => ({
        produtoId: item.produtoId,
        codigo: item.produtoCodigo,
        nome: item.produtoNome,
        unidadeMedida: item.unidadeMedida,
        controleEspecial: Boolean(item.controleEspecial),
        exigeReceituario: Boolean(item.exigeReceituario),
        quantidadeSolicitada: item.quantidadePadrao,
        observacao: item.observacao || "",
      }))
    );
    setErrors((prev) => ({ ...prev, itens: undefined }));
    toast.info(`Modelo "${modelo.nome}" aplicado ao carrinho do kit.`);
  };

  const handleAlterarItem = (produtoId, campo, valor) => {
    setItens((prev) =>
      prev.map((item) =>
        item.produtoId === produtoId ? { ...item, [campo]: valor } : item
      )
    );
  };

  const handleRemoverItem = (produtoId) => {
    setItens((prev) => prev.filter((item) => item.produtoId !== produtoId));
  };

  const handleRepetirAnterior = async () => {
    if (!meta.categoriaRepetir) return;
    setRepetindo(true);
    try {
      const ultima = await buscarUltimaSolicitacaoParaRepetir(meta.categoriaRepetir);
      setItens(
        (ultima.itens || []).map((i) => ({
          produtoId: i.produtoId,
          codigo: i.produtoCodigo,
          nome: i.produtoNome,
          unidadeMedida: i.unidadeMedida,
          controleEspecial: Boolean(i.controleEspecial),
          exigeReceituario: Boolean(i.exigeReceituario),
          quantidadeSolicitada: i.quantidadeSolicitada,
          observacao: i.observacao || "",
        }))
      );
      if (ultima.animalId && ultima.animalNome) {
        setAnimalSelecionado({
          id: ultima.animalId,
          nome: ultima.animalNome,
          codigoProntuario: ultima.animalProntuario,
        });
        setPacienteAvulso("");
      } else if (ultima.pacienteAvulso) {
        setAnimalSelecionado(null);
        setPacienteAvulso(ultima.pacienteAvulso);
      }
      if (ultima.setor) {
        if (SETORES_HVU.includes(ultima.setor)) {
          setSetorSelecionado(ultima.setor);
          setSetorOutro("");
        } else {
          setSetorSelecionado(OUTRO_SETOR_VALUE);
          setSetorOutro(ultima.setor);
        }
      }
      if (ultima.observacoesMedico) {
        setObservacoesMedico(ultima.observacoesMedico);
      }
      toast.info(`Itens carregados a partir do protocolo ${ultima.numeroProtocoloOrigem}.`);
    } catch (error) {
      toast.warning(extractApiErrorMessage(error, "Você ainda não possui solicitação anterior nesta categoria."));
    } finally {
      setRepetindo(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (isSubmitting || bloqueadoPorSuspensao) return;

    const setorFinal = resolverSetorFinal(setorSelecionado, setorOutro);

    let created = null;
    if (isControlados) {
      const validationErrors = validateNovaSolicitacaoForm(itens);
      if (!setorFinal) validationErrors.setor = "Selecione ou informe o setor solicitante.";
      setErrors(validationErrors);
      if (Object.keys(validationErrors).length > 0) return;
      setIsSubmitting(true);
      try {
        const payload = buildAbrirSolicitacaoGeralPayload({
          animalId: animalSelecionado?.id,
          pacienteAvulso: animalSelecionado ? null : pacienteAvulso,
          setor: setorFinal,
          itens,
          observacoesMedico,
          justificativaForaExpediente,
          justificativaReservaPessoal,
        });
        created = await abrirSolicitacaoControlados(payload);
      } catch (error) {
        toast.error(extractApiErrorMessage(error, "Não foi possível abrir a requisição de controlados."));
        setIsSubmitting(false);
        return;
      }
    } else if (isContingencia) {
      const validationErrors = validateContingenciaForm({
        motivoContingencia,
        justificativaContingencia,
        itens,
      });
      if (isFarmaceutico && !medicoSelecionadoId) {
        validationErrors.medicoId = "Selecione o médico veterinário responsável.";
      }
      if (!setorFinal) validationErrors.setor = "Selecione ou informe o setor solicitante.";
      setErrors(validationErrors);
      if (Object.keys(validationErrors).length > 0) return;
      setIsSubmitting(true);
      try {
        created = await abrirSolicitacaoContingencia({
          animalId: animalSelecionado?.id ? Number(animalSelecionado.id) : null,
          pacienteAvulso: animalSelecionado ? null : (pacienteAvulso.trim() || null),
          categoria: null,
          setor: setorFinal,
          medicoId: isFarmaceutico ? Number(medicoSelecionadoId) : null,
          motivoContingencia: motivoContingencia.trim(),
          justificativaContingencia: justificativaContingencia.trim(),
          observacoesMedico: observacoesMedico.trim() || null,
          itens: itens.map((item) => ({
            produtoId: Number(item.produtoId),
            quantidadeSolicitada: Number(item.quantidadeSolicitada),
            observacao: String(item.observacao || "").trim() || null,
          })),
        });
      } catch (error) {
        toast.error(extractApiErrorMessage(error, "Não foi possível registrar a solicitação em contingência."));
        setIsSubmitting(false);
        return;
      }
    } else if (isKit) {
      const { errors: validationErrors, exigeUrgencia, dataProcedimentoIso } = validateKitCirurgicoForm({
        dataProcedimento,
        horaProcedimento,
        urgenciaKit,
        justificativaUrgenciaKit,
        itens,
      });
      if (!setorFinal) validationErrors.setor = "Selecione ou informe o setor solicitante.";
      setErrors(validationErrors);
      if (Object.keys(validationErrors).length > 0) return;
      setIsSubmitting(true);
      try {
        created = await abrirKitCirurgico({
          animalId: animalSelecionado?.id ? Number(animalSelecionado.id) : null,
          pacienteAvulso: animalSelecionado ? null : (pacienteAvulso.trim() || null),
          setor: setorFinal,
          dataProcedimento: dataProcedimentoIso,
          urgenciaKit: Boolean(urgenciaKit || exigeUrgencia),
          justificativaUrgenciaKit: (urgenciaKit || exigeUrgencia) ? justificativaUrgenciaKit.trim() : null,
          observacoesMedico: observacoesMedico.trim() || null,
          itens: itens.map((item) => ({
            produtoId: Number(item.produtoId),
            quantidadeSolicitada: Number(item.quantidadeSolicitada),
            observacao: String(item.observacao || "").trim() || null,
          })),
        });
      } catch (error) {
        toast.error(extractApiErrorMessage(error, "Não foi possível enviar a solicitação de kit cirúrgico."));
        setIsSubmitting(false);
        return;
      }
    }

    if (created) {
      toast.success(`Solicitação ${created.numeroProtocolo} registrada com sucesso.`);
      router.push(
        isFarmaceutico
          ? `/sfar/farmaceutico/solicitacoes/${created.id}`
          : `/sfar/medico/solicitacoes/${created.id}`
      );
    }
    setIsSubmitting(false);
  };

  return (
    <>
      <PageHeader
        icon={meta.icon}
        title={meta.title}
        subtitle={meta.subtitle}
        actions={
          <>
            {meta.categoriaRepetir && (
              <SfarButton
                variant="secondary"
                icon="rotateLeft"
                disabled={repetindo || bloqueadoPorSuspensao}
                onClick={handleRepetirAnterior}
              >
                {repetindo ? "Carregando..." : "Repetir solicitação anterior"}
              </SfarButton>
            )}
            <SfarButton
              variant="secondary"
              icon="arrowLeft"
              onClick={() => router.push(isFarmaceutico ? "/sfar/farmaceutico/solicitacoes" : "/sfar/medico")}
            >
              {isFarmaceutico ? "Voltar às Solicitações" : "Voltar ao Painel"}
            </SfarButton>
          </>
        }
      />

      {bloqueadoPorSuspensao && (
        <div
          style={{
            display: "flex",
            alignItems: "flex-start",
            gap: 12,
            padding: "14px 18px",
            borderRadius: 12,
            background: "#FEF2F2",
            border: "1px solid #FECACA",
            color: "#991B1B",
            marginBottom: 18,
            fontSize: 13.5,
          }}
        >
          <SfarIcon name="ban" size={18} />
          <div>
            <strong>
              {isContingencia
                ? "Benefício de contingência temporariamente suspenso."
                : "Solicitações de novos kits cirúrgicos temporariamente suspensas."}
            </strong>
            <div style={{ marginTop: 4 }}>
              {isContingencia
                ? `Regularize as solicitações em contingência com prazo vencido (${(restricoes?.protocolosContingenciaAtrasados || []).join(", ")}) na tela de ${isFarmaceutico ? "Solicitações" : "Minhas Solicitações"} para liberar novamente o recurso.`
                : `Regularize a devolução dos kits em atraso (${(restricoes?.protocolosKitAtrasados || []).join(", ")}) para liberar novas solicitações de kit cirúrgico.`}
            </div>
            <div style={{ marginTop: 10 }}>
              <SfarButton
                variant="secondary"
                icon={isContingencia ? "clockRotateLeft" : "rotateLeft"}
                onClick={() =>
                  router.push(
                    isContingencia
                      ? isFarmaceutico
                        ? "/sfar/farmaceutico/solicitacoes"
                        : "/sfar/medico/solicitacoes"
                      : "/sfar/medico/devolucao"
                  )
                }
              >
                {isContingencia
                  ? isFarmaceutico
                    ? "Ir para Solicitações"
                    : "Ir para Minhas Solicitações"
                  : "Registrar Devolução Agora"}
              </SfarButton>
            </div>
          </div>
        </div>
      )}

      {expediente && !expediente.dentroExpediente && !isContingencia && (
        <div
          style={{
            display: "flex",
            alignItems: "flex-start",
            gap: 12,
            padding: "12px 16px",
            borderRadius: 10,
            background: "#FFFBEB",
            border: "1px solid #FDE68A",
            color: "#92400E",
            marginBottom: 18,
            fontSize: 13,
          }}
        >
          <SfarIcon name="warning" size={16} />
          <div>
            <strong>Fora do horário de expediente da farmácia.</strong> Esta requisição será encaminhada para
            processamento a partir de {formatDateTimeBr(expediente.proximoInicioExpediente)}.
          </div>
        </div>
      )}

      <div className={dashStyles.bannerInfo}>
        <SfarIcon name="circleInfo" size={18} />
        <span>
          {isControlados && (
            <>
              <strong>Medicamentos de controle especial:</strong> exigem registro de número de receituário pela
              farmácia no momento da dispensação. Retirada em até 4 dias úteis após a liberação.
            </>
          )}
          {isContingencia && (
            <>
              <strong>Prazo de regularização:</strong> solicitações em contingência têm atendimento imediato pela
              farmácia e devem ser regularizadas pelo médico em até <strong>48 horas úteis</strong>.
            </>
          )}
          {isKit && (
            <>
              <strong>Antecedência e devolução:</strong> envie a lista com pelo menos <strong>24 horas</strong> de
              antecedência (salvo urgência justificada). Após o procedimento, realize a devolução das sobras e
              embalagens para conferência da farmácia.
            </>
          )}
        </span>
      </div>

      <form onSubmit={handleSubmit}>
        {/* Médico Responsável (quando registrada pelo farmacêutico) */}
        {isFarmaceutico && isContingencia && (
          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 20,
              marginBottom: 18,
            }}
          >
            <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
              Médico Veterinário Responsável <span className={ui.requiredMark}>*</span>
            </h2>
            <div className={ui.formGrid}>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="sfar-contingencia-medico">
                  Selecione o Médico Solicitante <span className={ui.requiredMark}>*</span>
                </label>
                <select
                  id="sfar-contingencia-medico"
                  className={ui.formControl}
                  value={medicoSelecionadoId}
                  onChange={(e) => {
                    setMedicoSelecionadoId(e.target.value);
                    setErrors((prev) => ({ ...prev, medicoId: undefined }));
                  }}
                >
                  <option value="">Selecione o médico responsável...</option>
                  {medicosOpcoes.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.nome} {m.crmv ? `· CRMV ${m.crmv}` : ""}
                    </option>
                  ))}
                </select>
                {errors.medicoId && <span className={ui.formErrorText}>{errors.medicoId}</span>}
              </div>
            </div>
          </section>
        )}

        {/* Setor Solicitante */}
        <section
          style={{
            background: "#FFFFFF",
            border: "1px solid #E5E7EB",
            borderRadius: 14,
            padding: 20,
            marginBottom: 18,
          }}
        >
          <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
            Setor Solicitante <span className={ui.requiredMark}>*</span>
          </h2>
          <div className={ui.formGrid}>
            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="sfar-especial-setor">
                Setor do HVU <span className={ui.requiredMark}>*</span>
              </label>
              <select
                id="sfar-especial-setor"
                className={ui.formControl}
                value={setorSelecionado}
                onChange={(e) => {
                  setSetorSelecionado(e.target.value);
                  setErrors((prev) => ({ ...prev, setor: undefined }));
                }}
              >
                <option value="">Selecione o setor...</option>
                {SETORES_HVU.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
                <option value={OUTRO_SETOR_VALUE}>Outro setor...</option>
              </select>
              {errors.setor && <span className={ui.formErrorText}>{errors.setor}</span>}
            </div>
            {setorSelecionado === OUTRO_SETOR_VALUE && (
              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-especial-setor-outro">
                  Especificar Setor <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-especial-setor-outro"
                  type="text"
                  maxLength={120}
                  className={ui.formControl}
                  placeholder="Informe o nome do setor..."
                  value={setorOutro}
                  onChange={(e) => {
                    setSetorOutro(e.target.value);
                    setErrors((prev) => ({ ...prev, setor: undefined }));
                  }}
                />
              </div>
            )}
          </div>
        </section>

        {/* 1. Modelos básicos de Kit (somente modo kit) */}
        {isKit && modelosKit.length > 0 && (
          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 20,
              marginBottom: 18,
            }}
          >
            <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 10px 0", color: "#111827" }}>
              Modelos Padronizados de Kit Cirúrgico (opcional)
            </h2>
            <div style={{ display: "flex", flexWrap: "wrap", gap: 10 }}>
              {modelosKit.map((modelo) => (
                <button
                  key={modelo.id}
                  type="button"
                  onClick={() => handleAplicarModeloKit(modelo)}
                  style={{
                    border: "1px solid #BFE0CF",
                    background: "#EEF8F3",
                    color: "#1F4734",
                    borderRadius: 10,
                    padding: "10px 14px",
                    textAlign: "left",
                    cursor: "pointer",
                  }}
                >
                  <div style={{ fontWeight: 600, fontSize: 13 }}>{modelo.nome}</div>
                  <div style={{ fontSize: 12, color: "#4B5563", marginTop: 2 }}>
                    {(modelo.itens || []).length} item(ns) · clique para preencher o carrinho
                  </div>
                </button>
              ))}
            </div>
          </section>
        )}

        {/* 2. Agenda do Procedimento (somente modo kit) */}
        {isKit && (
          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 20,
              marginBottom: 18,
            }}
          >
            <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
              1. Agenda do Procedimento Cirúrgico
            </h2>
            <div className={ui.formGrid}>
              <div className={ui.formGroup}>
                <label className={ui.formLabel}>
                  Data do Procedimento <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  type="date"
                  className={ui.formControl}
                  value={dataProcedimento}
                  onChange={(e) => setDataProcedimento(e.target.value)}
                  min={getDataLocalInput(0)}
                />
              </div>
              <div className={ui.formGroup}>
                <label className={ui.formLabel}>
                  Horário do Procedimento <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  type="time"
                  className={ui.formControl}
                  value={horaProcedimento}
                  onChange={(e) => setHoraProcedimento(e.target.value)}
                />
              </div>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.checkboxRow}>
                  <input
                    type="checkbox"
                    checked={Boolean(urgenciaKit || exigeUrgenciaKit)}
                    disabled={exigeUrgenciaKit}
                    onChange={(e) => setUrgenciaKit(e.target.checked)}
                  />
                  <span>
                    Procedimento de urgência (antecedência inferior a 24 horas — sujeito à autorização da farmácia)
                  </span>
                </label>
              </div>
              {(urgenciaKit || exigeUrgenciaKit) && (
                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.formLabel}>
                    Justificativa de Urgência Cirúrgica <span className={ui.requiredMark}>*</span>
                  </label>
                  <textarea
                    className={`${ui.formControl} ${ui.formTextarea}`}
                    rows={2}
                    placeholder="Descreva a justificativa clínica da urgência para autorização da farmácia..."
                    value={justificativaUrgenciaKit}
                    onChange={(e) => setJustificativaUrgenciaKit(e.target.value)}
                  />
                  {errors.justificativaUrgenciaKit && (
                    <span className={ui.formErrorText}>{errors.justificativaUrgenciaKit}</span>
                  )}
                </div>
              )}
              {errors.dataProcedimento && (
                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <span className={ui.formErrorText}>{errors.dataProcedimento}</span>
                </div>
              )}
            </div>
          </section>
        )}

        {/* 2B. Motivo e Justificativa (somente modo contingência) */}
        {isContingencia && (
          <section
            style={{
              background: "#FFFFFF",
              border: "1px solid #E5E7EB",
              borderRadius: 14,
              padding: 20,
              marginBottom: 18,
            }}
          >
            <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
              1. Motivo e Justificativa da Contingência
            </h2>
            <div className={ui.formGrid}>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel}>
                  Motivo da Contingência <span className={ui.requiredMark}>*</span>
                </label>
                <select
                  className={ui.formControl}
                  value={motivoContingencia}
                  onChange={(e) => setMotivoContingencia(e.target.value)}
                >
                  {MOTIVOS_CONTINGENCIA.map((m) => (
                    <option key={m} value={m}>
                      {m}
                    </option>
                  ))}
                </select>
                {errors.motivoContingencia && (
                  <span className={ui.formErrorText}>{errors.motivoContingencia}</span>
                )}
              </div>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel}>
                  Justificativa Detalhada <span className={ui.requiredMark}>*</span>
                </label>
                <textarea
                  className={`${ui.formControl} ${ui.formTextarea}`}
                  rows={3}
                  placeholder="Descreva a situação de urgência assistencial ou indisponibilidade que motivou a contingência..."
                  value={justificativaContingencia}
                  onChange={(e) => setJustificativaContingencia(e.target.value)}
                />
                {errors.justificativaContingencia && (
                  <span className={ui.formErrorText}>{errors.justificativaContingencia}</span>
                )}
              </div>
            </div>
          </section>
        )}

        {/* Paciente / Animal (opcional) */}
        <section
          style={{
            background: "#FFFFFF",
            border: "1px solid #E5E7EB",
            borderRadius: 14,
            padding: 20,
            marginBottom: 18,
          }}
        >
          <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
            Paciente (opcional)
          </h2>
          {animalSelecionado ? (
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                padding: "12px 14px",
                borderRadius: 10,
                background: "#EEF8F3",
                border: "1px solid #BFE0CF",
              }}
            >
              <div>
                <strong>{animalSelecionado.nome}</strong>
                {animalSelecionado.codigoProntuario && (
                  <span style={{ marginLeft: 8, fontSize: 12, color: "#327053" }}>
                    Prontuário: {animalSelecionado.codigoProntuario}
                  </span>
                )}
              </div>
              <SfarButton
                variant="secondary"
                icon="close"
                onClick={() => setAnimalSelecionado(null)}
              >
                Remover
              </SfarButton>
            </div>
          ) : (
            <>
              <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
                <input
                  type="text"
                  className={ui.formControl}
                  style={{ flex: 1, minWidth: 240 }}
                  placeholder="Buscar paciente por nome ou número de prontuário..."
                  value={buscaAnimal}
                  onChange={(e) => setBuscaAnimal(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") {
                      e.preventDefault();
                      handleBuscarAnimais();
                    }
                  }}
                />
                <SfarButton
                  variant="secondary"
                  icon="search"
                  disabled={buscandoAnimais}
                  onClick={handleBuscarAnimais}
                >
                  {buscandoAnimais ? "Buscando..." : "Pesquisar Paciente"}
                </SfarButton>
              </div>
              {animaisEncontrados.length > 0 && (
                <div style={{ marginTop: 10, display: "flex", flexWrap: "wrap", gap: 8 }}>
                  {animaisEncontrados.map((a) => (
                    <button
                      key={a.id}
                      type="button"
                      onClick={() => {
                        setAnimalSelecionado(a);
                        setPacienteAvulso("");
                        setAnimaisEncontrados([]);
                      }}
                      style={{
                        border: "1px solid #D1D5DB",
                        background: "#FFFFFF",
                        borderRadius: 8,
                        padding: "8px 12px",
                        fontSize: 13,
                        cursor: "pointer",
                      }}
                    >
                      <strong>{a.nome}</strong>
                      {a.codigoProntuario ? ` · Pront. ${a.codigoProntuario}` : ""}
                      {a.especieNome ? ` (${a.especieNome})` : ""}
                    </button>
                  ))}
                </div>
              )}

              <div className={ui.formGroup} style={{ marginTop: 14 }}>
                <label className={ui.formLabel} htmlFor="sfar-especial-paciente-avulso">
                  Ou informe paciente/caso avulso (opcional — sem cadastro no HVU)
                </label>
                <input
                  id="sfar-especial-paciente-avulso"
                  type="text"
                  maxLength={180}
                  className={ui.formControl}
                  placeholder="Ex.: Canino SRD sem tutor — Necropsia #42, ou deixe vazio para uso do setor"
                  value={pacienteAvulso}
                  onChange={(e) => setPacienteAvulso(e.target.value)}
                  disabled={isSubmitting}
                />
              </div>
            </>
          )}
        </section>

        {/* Seleção de produtos e carrinho */}
        <section
          style={{
            background: "#FFFFFF",
            border: "1px solid #E5E7EB",
            borderRadius: 14,
            padding: 20,
            marginBottom: 18,
          }}
        >
          <h2 style={{ fontSize: 15, fontWeight: 600, margin: "0 0 12px 0", color: "#111827" }}>
            {isControlados ? "Medicamentos Controlados Solicitados" : "Itens Solicitados"}
          </h2>

          <div className={ui.searchInputWrap} style={{ marginBottom: 12 }}>
            <span className={ui.searchIcon}>
              <SfarIcon name="search" size={14} />
            </span>
            <input
              type="text"
              className={ui.searchInput}
              placeholder={
                isControlados
                  ? "Buscar medicamento de controle especial por nome ou código..."
                  : "Buscar produto por nome ou código para adicionar ao carrinho..."
              }
              value={buscaProduto}
              onChange={(e) => setBuscaProduto(e.target.value)}
            />
          </div>

          <div style={{ display: "flex", flexWrap: "wrap", gap: 8, marginBottom: 16 }}>
            {produtosFiltrados.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => handleAdicionarProduto(p)}
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  gap: 6,
                  border: "1px solid #D1D5DB",
                  background: "#FFFFFF",
                  borderRadius: 8,
                  padding: "6px 10px",
                  fontSize: 12.5,
                  cursor: "pointer",
                }}
              >
                <SfarIcon name="plus" size={11} />
                <span>
                  <strong>{p.codigo}</strong> — {p.nome} ({p.unidadeMedida})
                </span>
                {p.controleEspecial && (
                  <StatusBadge tone="purple" icon="shield">
                    Controlado
                  </StatusBadge>
                )}
              </button>
            ))}
            {produtosFiltrados.length === 0 && (
              <span style={{ fontSize: 13, color: "#6B7280" }}>
                Nenhum produto disponível para o termo informado.
              </span>
            )}
          </div>

          {errors.itens && (
            <div style={{ marginBottom: 10 }}>
              <span className={ui.formErrorText}>{errors.itens}</span>
            </div>
          )}

          {itens.length > 0 && (
            <div className={ui.tableScroll}>
              <table className={ui.table}>
                <thead>
                  <tr>
                    <th>Produto</th>
                    <th style={{ width: 130 }}>Quantidade</th>
                    <th>Observação do Item</th>
                    <th className={ui.alignRight}>Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {itens.map((item) => (
                    <tr key={item.produtoId}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{item.nome}</div>
                        <div style={{ fontSize: 12, color: "#6B7280" }}>
                          {item.codigo} · {item.unidadeMedida}
                          {item.controleEspecial ? " · Controle especial" : ""}
                        </div>
                      </td>
                      <td>
                        <input
                          type="number"
                          min={1}
                          className={ui.formControl}
                          value={item.quantidadeSolicitada}
                          onChange={(e) =>
                            handleAlterarItem(item.produtoId, "quantidadeSolicitada", Number(e.target.value))
                          }
                        />
                      </td>
                      <td>
                        <input
                          type="text"
                          className={ui.formControl}
                          placeholder="Posologia ou observação opcional..."
                          value={item.observacao}
                          onChange={(e) =>
                            handleAlterarItem(item.produtoId, "observacao", e.target.value)
                          }
                        />
                      </td>
                      <td className={ui.alignRight}>
                        <button
                          type="button"
                          className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
                          title="Remover item"
                          onClick={() => handleRemoverItem(item.produtoId)}
                        >
                          <SfarIcon name="trash" size={14} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        {/* Observações e envio */}
        <section
          style={{
            background: "#FFFFFF",
            border: "1px solid #E5E7EB",
            borderRadius: 14,
            padding: 20,
            marginBottom: 20,
          }}
        >
          <div className={ui.formGrid}>
            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel}>Observações do Médico</label>
              <textarea
                className={`${ui.formControl} ${ui.formTextarea}`}
                rows={3}
                placeholder="Informações complementares para a equipe da farmácia..."
                value={observacoesMedico}
                onChange={(e) => setObservacoesMedico(e.target.value)}
              />
            </div>

            {isControlados && expediente && !expediente.dentroExpediente && (
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel}>Justificativa para Solicitação Fora do Expediente (opcional)</label>
                <input
                  type="text"
                  className={ui.formControl}
                  value={justificativaForaExpediente}
                  onChange={(e) => setJustificativaForaExpediente(e.target.value)}
                />
              </div>
            )}

            {isControlados && (
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel}>Justificativa Técnica de Demanda Extraordinária (opcional)</label>
                <input
                  type="text"
                  className={ui.formControl}
                  placeholder="Preencha caso a quantidade esteja acima da sua média habitual..."
                  value={justificativaReservaPessoal}
                  onChange={(e) => setJustificativaReservaPessoal(e.target.value)}
                />
              </div>
            )}
          </div>

          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              marginTop: 18,
              flexWrap: "wrap",
              gap: 12,
            }}
          >
            <span style={{ fontSize: 13, color: "#6B7280" }}>
              Solicitante: <strong>{usuario?.nome || "Médico autenticado"}</strong>
            </span>
            <div style={{ display: "flex", gap: 10 }}>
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
                disabled={isSubmitting || bloqueadoPorSuspensao}
              >
                {isSubmitting ? "Enviando..." : meta.submitLabel}
              </SfarButton>
            </div>
          </div>
        </section>
      </form>
    </>
  );
}

export default NovaSolicitacaoEspecialForm;
