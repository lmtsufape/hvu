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
  listarSetoresSfar,
  buscarUltimaSolicitacaoParaRepetir,
  abrirSolicitacaoGeral,
} from "../services/solicitacaoService";
import {
  mergeSetoresSugestoes,
  formatDateTimeBr,
  formatQtdSolicitacao,
  getUnidadeConsumoProduto,
  validateNovaSolicitacaoForm,
  buildAbrirSolicitacaoGeralPayload,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";
import PacienteSolicitacaoSection, {
  EMPTY_PACIENTE_AVULSO,
} from "./PacienteSolicitacaoSection";
import dashStyles from "../../shared/components/SfarDashboard.module.css";

function NovaSolicitacaoGeralForm({ usuario }) {
  const router = useRouter();
  const [expediente, setExpediente] = useState(null);
  const [produtosOpcoes, setProdutosOpcoes] = useState([]);
  const [setoresSugestoes, setSetoresSugestoes] = useState(() => mergeSetoresSugestoes([]));
  const [buscaProduto, setBuscaProduto] = useState("");

  const [modoPaciente, setModoPaciente] = useState("nenhum");
  const [animalSelecionado, setAnimalSelecionado] = useState(null);
  const [pacienteAvulsoDados, setPacienteAvulsoDados] = useState({ ...EMPTY_PACIENTE_AVULSO });

  const [setor, setSetor] = useState("");
  const [itens, setItens] = useState([]);
  const [observacoesMedico, setObservacoesMedico] = useState("");
  const [justificativaForaExpediente, setJustificativaForaExpediente] = useState("");
  const [justificativaReservaPessoal, setJustificativaReservaPessoal] = useState("");
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [repetindo, setRepetindo] = useState(false);

  useEffect(() => {
    Promise.all([
      obterStatusExpediente().catch(() => null),
      listarOpcoesProdutos({ controleEspecial: false }).catch(() => []),
      listarSetoresSfar().catch(() => []),
    ]).then(([exp, prods, setores]) => {
      setExpediente(exp);
      const lista = Array.isArray(prods) ? prods.filter((p) => !p.controleEspecial) : [];
      setProdutosOpcoes(lista);
      setSetoresSugestoes(mergeSetoresSugestoes(setores));
    });
  }, []);

  const produtosFiltrados = useMemo(() => {
    const q = buscaProduto.trim().toLowerCase();
    const idsNoCarrinho = new Set(itens.map((i) => Number(i.produtoId)));
    return produtosOpcoes
      .filter((p) => !idsNoCarrinho.has(Number(p.id)))
      .filter((p) => {
        if (!q) return true;
        return (
          String(p.nome || "").toLowerCase().includes(q) ||
          String(p.codigo || "").toLowerCase().includes(q)
        );
      })
      .slice(0, 12);
  }, [produtosOpcoes, buscaProduto, itens]);

  const adicionarProdutoAoCarrinho = (produto) => {
    if (isSubmitting) return;
    setItens((prev) => [
      ...prev,
      {
        produtoId: produto.id,
        produtoCodigo: produto.codigo,
        produtoNome: produto.nome,
        unidadeMedida: getUnidadeConsumoProduto(produto),
        fracionavel: Boolean(produto.fracionavel),
        conteudoPorUnidade: produto.conteudoPorUnidade || null,
        unidadeConteudo: produto.unidadeConteudo || null,
        controleEspecial: false,
        exigeReceituario: Boolean(produto.exigeReceituario),
        quantidadeSolicitada: "1",
        observacao: "",
      },
    ]);
    setErrors((prev) => ({ ...prev, itens: undefined }));
  };

  const atualizarItem = (produtoId, field, value) => {
    setItens((prev) =>
      prev.map((item) => (item.produtoId === produtoId ? { ...item, [field]: value } : item))
    );
    setErrors((prev) => ({ ...prev, itens: undefined }));
  };

  const removerItem = (produtoId) => {
    if (isSubmitting) return;
    setItens((prev) => prev.filter((item) => item.produtoId !== produtoId));
  };

  const handleRepetirAnterior = async () => {
    if (repetindo || isSubmitting) return;
    setRepetindo(true);
    try {
      const ultima = await buscarUltimaSolicitacaoParaRepetir("GERAL");
      const novosItens = (ultima.itens || [])
        .filter((i) => !i.controleEspecial)
        .map((i) => ({
          produtoId: i.produtoId,
          produtoCodigo: i.produtoCodigo,
          produtoNome: i.produtoNome,
          unidadeMedida: i.unidadeMedida,
          fracionavel: Boolean(i.fracionavel),
          conteudoPorUnidade: i.conteudoPorUnidade || null,
          unidadeConteudo: i.unidadeConteudo || null,
          controleEspecial: false,
          exigeReceituario: Boolean(i.exigeReceituario),
          quantidadeSolicitada: String(i.quantidadeSolicitada),
          observacao: i.observacao || "",
        }));
      setItens(novosItens);
      if (ultima.animalId) {
        setModoPaciente("cadastrado");
        setAnimalSelecionado({
          id: ultima.animalId,
          nome: ultima.animalNome,
          codigoProntuario: ultima.animalProntuario,
        });
        setPacienteAvulsoDados({ ...EMPTY_PACIENTE_AVULSO });
      } else if (ultima.pacienteAvulso) {
        setModoPaciente("avulso");
        setAnimalSelecionado(null);
        setPacienteAvulsoDados({ ...EMPTY_PACIENTE_AVULSO, nome: ultima.pacienteAvulso });
      } else {
        setModoPaciente("nenhum");
        setAnimalSelecionado(null);
        setPacienteAvulsoDados({ ...EMPTY_PACIENTE_AVULSO });
      }
      if (ultima.setor) {
        setSetor(ultima.setor);
      }
      if (ultima.observacoesMedico) {
        setObservacoesMedico(ultima.observacoesMedico);
      }
      toast.success(`Itens carregados da solicitação ${ultima.numeroProtocoloOrigem}.`);
    } catch (error) {
      toast.info(
        extractApiErrorMessage(error, "Você ainda não possui solicitação geral anterior para repetir.")
      );
    } finally {
      setRepetindo(false);
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateNovaSolicitacaoForm(itens);
    const setorFinal = String(setor || "").trim();
    if (!setorFinal) {
      validationErrors.setor = "Informe o setor solicitante.";
    }
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      toast.error(validationErrors.setor || validationErrors.itens);
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = buildAbrirSolicitacaoGeralPayload({
        animalId: modoPaciente === "cadastrado" ? animalSelecionado?.id || null : null,
        pacienteAvulso: null,
        pacienteAvulsoDados: modoPaciente === "avulso" ? pacienteAvulsoDados : null,
        setor: setorFinal,
        itens,
        observacoesMedico,
        justificativaForaExpediente,
        justificativaReservaPessoal,
      });
      const criada = await abrirSolicitacaoGeral(payload);
      toast.success(`Solicitação ${criada.numeroProtocolo} registrada com sucesso.`);
      router.push(`/sfar/medico/solicitacoes/${criada.id}`);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível registrar a solicitação.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const foraExpediente = expediente && expediente.dentroExpediente === false;

  return (
    <>
      <PageHeader
        icon="clipboardList"
        title="Nova Solicitação Geral"
        subtitle="Solicite medicamentos e materiais para atendimento clínico. Retirada em até 4 dias úteis após a liberação."
        actions={
          <>
            <SfarButton
              variant="secondary"
              icon="rotateLeft"
              disabled={isSubmitting || repetindo}
              onClick={handleRepetirAnterior}
            >
              {repetindo ? "Carregando..." : "Repetir solicitação anterior"}
            </SfarButton>
            <SfarButton
              variant="ghost"
              icon="arrowLeft"
              disabled={isSubmitting}
              onClick={() => router.push("/sfar/medico/solicitacoes")}
            >
              Minhas Solicitações
            </SfarButton>
          </>
        }
      />

      <div className={dashStyles.bannerInfo}>
        <SfarIcon name="circleInfo" size={18} />
        <span>
          <strong>Prazo de retirada:</strong> após a farmácia liberar os itens, a retirada deve ocorrer
          em até <strong>4 dias úteis</strong>. Expediente: seg–sex, das 07h30 às 12h00 e das 13h00 às 16h30.
          {foraExpediente && (
            <>
              {" "}
              No momento estamos fora do expediente — sua solicitação será processada a partir de{" "}
              <strong>{formatDateTimeBr(expediente.proximoInicioExpediente)}</strong>.
            </>
          )}
        </span>
      </div>

      <form onSubmit={handleSubmit} noValidate>
        {/* 0. Setor Solicitante */}
        <section
          style={{
            backgroundColor: "#FFFFFF",
            border: "1px solid var(--sfar-border)",
            borderRadius: "var(--sfar-radius-md)",
            padding: 20,
            marginBottom: 20,
            boxShadow: "var(--sfar-shadow-sm)",
          }}
        >
          <h2 style={{ margin: "0 0 12px", fontSize: 16, fontWeight: 700 }}>
            Setor Solicitante <span className={ui.requiredMark}>*</span>
          </h2>
          <div className={ui.formGrid}>
            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel} htmlFor="sfar-geral-setor">
                Setor do HVU <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="sfar-geral-setor"
                type="text"
                list="sfar-setores-geral-list"
                maxLength={120}
                className={`${ui.formControl} ${errors.setor ? ui.formControlError : ""}`}
                placeholder="Digite ou escolha uma sugestão de setor (ex.: Ambulatório, Centro Cirúrgico, Aula Prática)..."
                value={setor}
                onChange={(e) => {
                  setSetor(e.target.value);
                  setErrors((prev) => ({ ...prev, setor: undefined }));
                }}
                disabled={isSubmitting}
              />
              <datalist id="sfar-setores-geral-list">
                {setoresSugestoes.map((s) => (
                  <option key={s} value={s} />
                ))}
              </datalist>
              {errors.setor && <span className={ui.formErrorText}>{errors.setor}</span>}
            </div>
          </div>
        </section>

        {/* 1. Paciente (opcional) */}
        <PacienteSolicitacaoSection
          titulo="1. Paciente (opcional)"
          modoPaciente={modoPaciente}
          onModoPacienteChange={setModoPaciente}
          animalSelecionado={animalSelecionado}
          onSelectAnimal={setAnimalSelecionado}
          pacienteAvulsoDados={pacienteAvulsoDados}
          onChangePacienteAvulsoDados={setPacienteAvulsoDados}
          disabled={isSubmitting}
        />

        {/* 2. Seleção de Produtos e Carrinho */}
        <section
          style={{
            backgroundColor: "#FFFFFF",
            border: "1px solid var(--sfar-border)",
            borderRadius: "var(--sfar-radius-md)",
            padding: 20,
            marginBottom: 20,
            boxShadow: "var(--sfar-shadow-sm)",
          }}
        >
          <h2 style={{ margin: "0 0 6px", fontSize: 16, fontWeight: 700 }}>
            2. Itens Solicitados (Uso Comum)
          </h2>
          <p style={{ margin: "0 0 12px", fontSize: 13, color: "var(--sfar-text-secondary)" }}>
            Apenas itens e medicamentos de uso comum estão disponíveis aqui. Para medicamentos controlados, utilize a tela de{" "}
            <strong>Medicamentos Controlados</strong>.
          </p>

          <div className={ui.searchInputWrap} style={{ marginBottom: 12 }}>
            <SfarIcon name="search" size={14} className={ui.searchIcon} />
            <input
              type="text"
              className={ui.searchInput}
              placeholder="Pesquisar medicamento ou material por nome ou código..."
              value={buscaProduto}
              onChange={(e) => setBuscaProduto(e.target.value)}
              disabled={isSubmitting}
            />
          </div>

          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 8,
              marginBottom: 18,
            }}
          >
            {produtosFiltrados.map((prod) => (
              <button
                key={prod.id}
                type="button"
                disabled={isSubmitting}
                onClick={() => adicionarProdutoAoCarrinho(prod)}
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  gap: 8,
                  padding: "7px 12px",
                  borderRadius: "var(--sfar-radius-pill)",
                  border: "1px solid var(--sfar-border)",
                  backgroundColor: "#FFFFFF",
                  fontSize: 13,
                  cursor: "pointer",
                  color: "var(--sfar-text-primary)",
                }}
              >
                <SfarIcon name="plus" size={12} />
                <span>
                  <strong>{prod.codigo}</strong> — {prod.nome} (
                  {prod.fracionavel && prod.conteudoPorUnidade
                    ? `${getUnidadeConsumoProduto(prod)} · frasco ${formatQtdSolicitacao(prod.conteudoPorUnidade)} ${prod.unidadeConteudo}`
                    : prod.unidadeMedida}
                  )
                </span>
              </button>
            ))}
          </div>

          {errors.itens && (
            <p className={ui.formErrorText} style={{ marginBottom: 12 }}>
              {errors.itens}
            </p>
          )}

          {itens.length === 0 ? (
            <div
              style={{
                padding: 20,
                textAlign: "center",
                border: "1px dashed var(--sfar-border)",
                borderRadius: "var(--sfar-radius-sm)",
                color: "var(--sfar-text-secondary)",
                fontSize: 14,
              }}
            >
              Nenhum item adicionado ainda. Selecione os produtos acima para montar o carrinho.
            </div>
          ) : (
            <div className={ui.tableScroll}>
              <table className={ui.table}>
                <thead>
                  <tr>
                    <th>Produto</th>
                    <th style={{ width: 130 }}>Quantidade</th>
                    <th>Observação do Item</th>
                    <th className={ui.alignRight}>Remover</th>
                  </tr>
                </thead>
                <tbody>
                  {itens.map((item) => (
                    <tr key={item.produtoId}>
                      <td>
                        <div style={{ fontWeight: 600 }}>{item.produtoNome}</div>
                        <div style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                          {item.produtoCodigo} · {item.unidadeMedida}
                          {item.exigeReceituario ? " · Exige receituário na retirada" : ""}
                        </div>
                      </td>
                      <td>
                        <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
                          <input
                            type="number"
                            min={item.fracionavel ? "0.001" : "1"}
                            step={item.fracionavel ? "any" : "1"}
                            className={ui.formControl}
                            value={item.quantidadeSolicitada}
                            onChange={(e) =>
                              atualizarItem(item.produtoId, "quantidadeSolicitada", e.target.value)
                            }
                            disabled={isSubmitting}
                            aria-label={`Quantidade de ${item.produtoNome}`}
                          />
                          <span style={{ fontSize: 12, color: "var(--sfar-text-muted)", whiteSpace: "nowrap" }}>
                            {item.unidadeMedida}
                          </span>
                        </div>
                      </td>
                      <td>
                        <input
                          type="text"
                          className={ui.formControl}
                          placeholder="Posologia ou detalhe opcional..."
                          value={item.observacao}
                          onChange={(e) =>
                            atualizarItem(item.produtoId, "observacao", e.target.value)
                          }
                          maxLength={500}
                          disabled={isSubmitting}
                        />
                      </td>
                      <td className={ui.alignRight}>
                        <button
                          type="button"
                          className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
                          onClick={() => removerItem(item.produtoId)}
                          disabled={isSubmitting}
                          title="Remover item"
                          aria-label={`Remover ${item.produtoNome}`}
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

        {/* 3. Solicitante e Observações */}
        <section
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
            3. Solicitante e Observações
          </h2>

          <div className={ui.formGrid}>
            <div className={ui.formGroup}>
              <span className={ui.formLabel}>Médico Solicitante</span>
              <input
                type="text"
                className={ui.formControl}
                value={usuario?.nome || "Médico autenticado"}
                disabled
              />
            </div>

            <div className={ui.formGroup}>
              <span className={ui.formLabel}>Justificativa técnica (se volume acima do habitual)</span>
              <input
                type="text"
                className={ui.formControl}
                value={justificativaReservaPessoal}
                onChange={(e) => setJustificativaReservaPessoal(e.target.value)}
                placeholder="Opcional: informe se houver demanda atípica de atendimentos"
                maxLength={500}
                disabled={isSubmitting}
              />
            </div>

            {foraExpediente && (
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="sol-just-fora-exp">
                  Justificativa para solicitação fora do expediente (opcional)
                </label>
                <input
                  id="sol-just-fora-exp"
                  type="text"
                  className={ui.formControl}
                  value={justificativaForaExpediente}
                  onChange={(e) => setJustificativaForaExpediente(e.target.value)}
                  placeholder="Informe se houver situação atípica que exija prioridade no próximo expediente"
                  maxLength={500}
                  disabled={isSubmitting}
                />
              </div>
            )}

            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel} htmlFor="sol-obs-medico">
                Observações do Médico
              </label>
              <textarea
                id="sol-obs-medico"
                className={`${ui.formControl} ${ui.formTextarea}`}
                value={observacoesMedico}
                onChange={(e) => setObservacoesMedico(e.target.value)}
                placeholder="Informações complementares para a farmácia..."
                maxLength={2000}
                disabled={isSubmitting}
              />
            </div>
          </div>
        </section>

        <div style={{ display: "flex", justifyContent: "flex-end", gap: 12 }}>
          <SfarButton
            variant="secondary"
            disabled={isSubmitting}
            onClick={() => router.push("/sfar/medico")}
          >
            Cancelar
          </SfarButton>
          <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
            {isSubmitting ? "Enviando..." : "Confirmar Solicitação"}
          </SfarButton>
        </div>
      </form>
    </>
  );
}

export default NovaSolicitacaoGeralForm;
