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
  buscarUltimaSolicitacaoParaRepetir,
  abrirSolicitacaoGeral,
} from "../services/solicitacaoService";
import {
  SETORES_HVU,
  OUTRO_SETOR_VALUE,
  resolverSetorFinal,
  formatDateTimeBr,
  validateNovaSolicitacaoForm,
  buildAbrirSolicitacaoGeralPayload,
  extractApiErrorMessage,
} from "../utils/solicitacaoUtils";
import dashStyles from "../../shared/components/SfarDashboard.module.css";

function NovaSolicitacaoGeralForm({ usuario }) {
  const router = useRouter();
  const [expediente, setExpediente] = useState(null);
  const [produtosOpcoes, setProdutosOpcoes] = useState([]);
  const [buscaProduto, setBuscaProduto] = useState("");

  const [buscaAnimal, setBuscaAnimal] = useState("");
  const [animaisEncontrados, setAnimaisEncontrados] = useState([]);
  const [animalSelecionado, setAnimalSelecionado] = useState(null);
  const [pacienteAvulso, setPacienteAvulso] = useState("");
  const [buscandoAnimais, setBuscandoAnimais] = useState(false);

  const [setorSelecionado, setSetorSelecionado] = useState("");
  const [setorOutro, setSetorOutro] = useState("");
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
      listarOpcoesProdutos().catch(() => []),
    ]).then(([exp, prods]) => {
      setExpediente(exp);
      setProdutosOpcoes(Array.isArray(prods) ? prods : []);
    });
  }, []);

  useEffect(() => {
    const termo = buscaAnimal.trim();
    if (termo.length < 2) {
      setAnimaisEncontrados([]);
      return;
    }
    const timer = setTimeout(async () => {
      setBuscandoAnimais(true);
      try {
        const res = await pesquisarAnimaisSfar(termo);
        setAnimaisEncontrados(Array.isArray(res) ? res : []);
      } catch {
        setAnimaisEncontrados([]);
      } finally {
        setBuscandoAnimais(false);
      }
    }, 260);
    return () => clearTimeout(timer);
  }, [buscaAnimal]);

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
        unidadeMedida: produto.unidadeMedida,
        controleEspecial: Boolean(produto.controleEspecial),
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
      const novosItens = (ultima.itens || []).map((i) => ({
        produtoId: i.produtoId,
        produtoCodigo: i.produtoCodigo,
        produtoNome: i.produtoNome,
        unidadeMedida: i.unidadeMedida,
        controleEspecial: Boolean(i.controleEspecial),
        exigeReceituario: Boolean(i.exigeReceituario),
        quantidadeSolicitada: String(i.quantidadeSolicitada),
        observacao: i.observacao || "",
      }));
      setItens(novosItens);
      if (ultima.animalId) {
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
    const setorFinal = resolverSetorFinal(setorSelecionado, setorOutro);
    if (!setorFinal) {
      validationErrors.setor = "Selecione ou informe o setor solicitante.";
    }
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      toast.error(validationErrors.setor || validationErrors.itens);
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = buildAbrirSolicitacaoGeralPayload({
        animalId: animalSelecionado?.id || null,
        pacienteAvulso: animalSelecionado ? null : pacienteAvulso,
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
            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="sfar-geral-setor">
                Setor do HVU <span className={ui.requiredMark}>*</span>
              </label>
              <select
                id="sfar-geral-setor"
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
                <label className={ui.formLabel} htmlFor="sfar-geral-setor-outro">
                  Especificar Setor <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-geral-setor-outro"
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

        {/* 1. Paciente (opcional) */}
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
            1. Paciente (opcional)
          </h2>

          {animalSelecionado ? (
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                gap: 12,
                padding: 14,
                borderRadius: "var(--sfar-radius-sm)",
                backgroundColor: "var(--sfar-primary-soft)",
                border: "1px solid var(--sfar-primary-border)",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
                <SfarIcon name="paw" size={18} />
                <div>
                  <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
                    {animalSelecionado.nome}
                    {animalSelecionado.codigoProntuario
                      ? ` · Prontuário ${animalSelecionado.codigoProntuario}`
                      : ""}
                  </div>
                  {(animalSelecionado.especieNome || animalSelecionado.racaNome) && (
                    <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)" }}>
                      {[animalSelecionado.especieNome, animalSelecionado.racaNome]
                        .filter(Boolean)
                        .join(" · ")}
                    </div>
                  )}
                </div>
              </div>
              <SfarButton
                variant="ghost"
                size="sm"
                icon="close"
                disabled={isSubmitting}
                onClick={() => {
                  setAnimalSelecionado(null);
                  setBuscaAnimal("");
                }}
              >
                Remover vínculo
              </SfarButton>
            </div>
          ) : (
            <div>
              <div className={ui.searchInputWrap}>
                <SfarIcon name="search" size={14} className={ui.searchIcon} />
                <input
                  type="text"
                  className={ui.searchInput}
                  placeholder="Digite pelo menos 2 letras do nome do paciente ou código do prontuário..."
                  value={buscaAnimal}
                  onChange={(e) => setBuscaAnimal(e.target.value)}
                  disabled={isSubmitting}
                />
              </div>

              {buscandoAnimais && (
                <p style={{ fontSize: 12, color: "var(--sfar-text-muted)", margin: "8px 0 0" }}>
                  Buscando pacientes...
                </p>
              )}

              {!buscandoAnimais && animaisEncontrados.length > 0 && (
                <div
                  style={{
                    marginTop: 8,
                    border: "1px solid var(--sfar-border)",
                    borderRadius: "var(--sfar-radius-sm)",
                    maxHeight: 200,
                    overflowY: "auto",
                  }}
                >
                  {animaisEncontrados.map((animal) => (
                    <button
                      key={animal.id}
                      type="button"
                      onClick={() => {
                        setAnimalSelecionado(animal);
                        setPacienteAvulso("");
                        setAnimaisEncontrados([]);
                        setBuscaAnimal("");
                      }}
                      style={{
                        width: "100%",
                        textAlign: "left",
                        padding: "10px 14px",
                        border: "none",
                        borderBottom: "1px solid var(--sfar-border)",
                        background: "#FFFFFF",
                        cursor: "pointer",
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                      }}
                    >
                      <span>
                        <strong>{animal.nome}</strong>
                        {animal.especieNome ? ` · ${animal.especieNome}` : ""}
                        {animal.racaNome ? ` (${animal.racaNome})` : ""}
                      </span>
                      <span style={{ fontSize: 12, color: "var(--sfar-text-muted)" }}>
                        {animal.codigoProntuario || "Sem prontuário"}
                      </span>
                    </button>
                  ))}
                </div>
              )}

              <div className={ui.formGroup} style={{ marginTop: 14 }}>
                <label className={ui.formLabel} htmlFor="sfar-geral-paciente-avulso">
                  Ou informe paciente/caso avulso (opcional — sem cadastro no HVU)
                </label>
                <input
                  id="sfar-geral-paciente-avulso"
                  type="text"
                  maxLength={180}
                  className={ui.formControl}
                  placeholder="Ex.: Canino SRD sem tutor — Necropsia #42, ou deixe vazio para uso do setor"
                  value={pacienteAvulso}
                  onChange={(e) => setPacienteAvulso(e.target.value)}
                  disabled={isSubmitting}
                />
              </div>
            </div>
          )}
        </section>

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
          <h2 style={{ margin: "0 0 12px", fontSize: 16, fontWeight: 700 }}>
            2. Itens Solicitados
          </h2>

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
                  <strong>{prod.codigo}</strong> — {prod.nome} ({prod.unidadeMedida})
                </span>
                {prod.controleEspecial && (
                  <StatusBadge tone="purple" icon="shield">
                    Controlado
                  </StatusBadge>
                )}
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
                        <input
                          type="number"
                          min="1"
                          step="1"
                          className={ui.formControl}
                          value={item.quantidadeSolicitada}
                          onChange={(e) =>
                            atualizarItem(item.produtoId, "quantidadeSolicitada", e.target.value)
                          }
                          disabled={isSubmitting}
                          aria-label={`Quantidade de ${item.produtoNome}`}
                        />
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
