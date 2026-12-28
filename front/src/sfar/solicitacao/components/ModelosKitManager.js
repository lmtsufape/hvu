import React, { useCallback, useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
  DataTable,
  ConfirmModal,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
import {
  listarModelosKit,
  criarModeloKit,
  atualizarModeloKit,
  alterarStatusModeloKit,
  excluirModeloKit,
} from "../services/solicitacaoService";
import {
  extractApiErrorMessage,
  formatQtdSolicitacao,
  getUnidadeConsumoProduto,
  parseQtdSolicitacao,
} from "../utils/solicitacaoUtils";

function ModelosKitManager() {
  const [modelos, setModelos] = useState([]);
  const [produtos, setProdutos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editando, setEditando] = useState(null);
  const [nome, setNome] = useState("");
  const [descricao, setDescricao] = useState("");
  const [itens, setItens] = useState([]);
  const [produtoSelecionado, setProdutoSelecionado] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [confirmExcluir, setConfirmExcluir] = useState(null);

  const carregar = useCallback(async () => {
    setLoading(true);
    try {
      const [modelosData, prodsData] = await Promise.all([
        listarModelosKit(false),
        listarOpcoesProdutos(),
      ]);
      setModelos(Array.isArray(modelosData) ? modelosData : []);
      setProdutos(Array.isArray(prodsData) ? prodsData : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar os modelos de kit."));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const abrirNovo = () => {
    setEditando(null);
    setNome("");
    setDescricao("");
    setItens([]);
    setProdutoSelecionado("");
    setModalOpen(true);
  };

  const abrirEditar = (modelo) => {
    setEditando(modelo);
    setNome(modelo.nome || "");
    setDescricao(modelo.descricao || "");
    setItens(
      (modelo.itens || []).map((i) => ({
        produtoId: i.produtoId,
        produtoCodigo: i.produtoCodigo,
        produtoNome: i.produtoNome,
        unidadeMedida: i.unidadeMedida,
        fracionavel: Boolean(i.fracionavel),
        quantidadePadrao: String(i.quantidadePadrao),
        observacao: i.observacao || "",
      }))
    );
    setProdutoSelecionado("");
    setModalOpen(true);
  };

  const handleAdicionarItem = () => {
    const prod = produtos.find((p) => String(p.id) === String(produtoSelecionado));
    if (!prod) return;
    if (itens.some((i) => Number(i.produtoId) === Number(prod.id))) {
      toast.warning("Este produto já está no modelo.");
      return;
    }
    setItens((prev) => [
      ...prev,
      {
        produtoId: prod.id,
        produtoCodigo: prod.codigo,
        produtoNome: prod.nome,
        unidadeMedida: getUnidadeConsumoProduto(prod),
        fracionavel: Boolean(prod.fracionavel),
        quantidadePadrao: "1",
        observacao: "",
      },
    ]);
    setProdutoSelecionado("");
  };

  const handleSalvar = async (e) => {
    e.preventDefault();
    if (isSubmitting) return;
    if (!nome.trim()) {
      toast.warning("Informe o nome do modelo de kit.");
      return;
    }
    if (itens.length === 0) {
      toast.warning("Adicione ao menos um produto ao modelo de kit.");
      return;
    }
    setIsSubmitting(true);
    try {
      const payload = {
        nome: nome.trim(),
        descricao: descricao.trim() || null,
        ativo: editando ? editando.ativo : true,
        itens: itens.map((i) => ({
          produtoId: Number(i.produtoId),
          quantidadePadrao: parseQtdSolicitacao(i.quantidadePadrao),
          observacao: (i.observacao || "").trim() || null,
        })),
      };
      if (editando) {
        await atualizarModeloKit(editando.id, payload);
        toast.success("Modelo de kit atualizado com sucesso.");
      } else {
        await criarModeloKit(payload);
        toast.success("Modelo de kit criado com sucesso.");
      }
      setModalOpen(false);
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível salvar o modelo de kit."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleToggleAtivo = async (modelo) => {
    if (isSubmitting) return;
    setIsSubmitting(true);
    try {
      await alterarStatusModeloKit(modelo.id, !modelo.ativo);
      toast.success(modelo.ativo ? "Modelo inativado." : "Modelo reativado.");
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível alterar o status do modelo."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleConfirmarExclusao = async () => {
    if (!confirmExcluir || isSubmitting) return;
    setIsSubmitting(true);
    try {
      await excluirModeloKit(confirmExcluir.id);
      toast.success("Modelo excluído com sucesso.");
      setConfirmExcluir(null);
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível excluir o modelo."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const columns = [
    {
      key: "nome",
      label: "Modelo de Kit",
      render: (row) => (
        <div>
          <div style={{ fontWeight: 600 }}>{row.nome}</div>
          {row.descricao && <div style={{ fontSize: 12, color: "#6B7280" }}>{row.descricao}</div>}
        </div>
      ),
    },
    {
      key: "itens",
      label: "Composição",
      render: (row) => (
        <span style={{ fontSize: 13 }}>
          {(row.itens || [])
            .map((i) => {
              const qtd = `${formatQtdSolicitacao(i.quantidadePadrao)}${
                i.unidadeMedida ? ` ${i.unidadeMedida}` : ""
              }`;
              return i.observacao
                ? `${i.produtoNome} (${qtd} — ${i.observacao})`
                : `${i.produtoNome} (${qtd})`;
            })
            .join(", ")}
        </span>
      ),
    },
    {
      key: "ativo",
      label: "Status",
      render: (row) => (
        <StatusBadge tone={row.ativo ? "success" : "neutral"} icon={row.ativo ? "circleCheck" : "ban"}>
          {row.ativo ? "Ativo" : "Inativo"}
        </StatusBadge>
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
            title="Editar modelo"
            onClick={() => abrirEditar(row)}
          >
            <SfarIcon name="edit" size={14} />
          </button>
          <button
            type="button"
            className={ui.iconBtn}
            title={row.ativo ? "Inativar" : "Ativar"}
            disabled={isSubmitting}
            onClick={() => handleToggleAtivo(row)}
          >
            <SfarIcon name={row.ativo ? "ban" : "check"} size={14} />
          </button>
          <button
            type="button"
            className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
            title="Excluir modelo"
            disabled={isSubmitting}
            onClick={() => setConfirmExcluir(row)}
          >
            <SfarIcon name="trash" size={14} />
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="kitMedical"
        title="Modelos Padronizados de Kit Cirúrgico"
        subtitle="Configure conjuntos básicos de materiais e medicações para seleção rápida pelos médicos."
        actions={
          <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
            Novo Modelo de Kit
          </SfarButton>
        }
      />

      <DataTable
        columns={columns}
        data={modelos}
        loading={loading}
        emptyTitle="Nenhum modelo de kit cadastrado"
        emptyDescription="Crie modelos padronizados para agilizar a montagem de kits cirúrgicos."
      />

      {modalOpen && (
        <div className={ui.modalBackdrop}>
          <div className={`${ui.modalDialog} ${ui.modalDialogLg}`}>
            <div className={ui.modalHeader}>
              <div className={ui.modalTitleWrap}>
                <SfarIcon name="kitMedical" size={18} />
                <h3 className={ui.modalTitle}>
                  {editando ? "Editar Modelo de Kit" : "Novo Modelo de Kit Cirúrgico"}
                </h3>
              </div>
              <button
                type="button"
                className={ui.modalCloseBtn}
                onClick={() => setModalOpen(false)}
              >
                <SfarIcon name="close" size={16} />
              </button>
            </div>
            <form onSubmit={handleSalvar}>
              <div className={ui.modalBody}>
                <div className={ui.formGrid}>
                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>
                      Nome do Modelo <span className={ui.requiredMark}>*</span>
                    </label>
                    <input
                      type="text"
                      className={ui.formControl}
                      placeholder="Ex.: Kit Cirúrgico Básico — Ovariohisterectomia"
                      value={nome}
                      onChange={(e) => setNome(e.target.value)}
                    />
                  </div>
                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>Descrição</label>
                    <textarea
                      className={`${ui.formControl} ${ui.formTextarea}`}
                      rows={2}
                      value={descricao}
                      onChange={(e) => setDescricao(e.target.value)}
                    />
                  </div>
                  <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                    <label className={ui.formLabel}>Adicionar Produto ao Modelo</label>
                    <div style={{ display: "flex", gap: 8 }}>
                      <select
                        className={ui.formControl}
                        value={produtoSelecionado}
                        onChange={(e) => setProdutoSelecionado(e.target.value)}
                      >
                        <option value="">Selecione um produto ativo...</option>
                        {produtos.map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.codigo} — {p.nome} ({p.unidadeMedida})
                          </option>
                        ))}
                      </select>
                      <SfarButton variant="secondary" icon="plus" onClick={handleAdicionarItem}>
                        Adicionar
                      </SfarButton>
                    </div>
                  </div>
                </div>

                {itens.length > 0 && (
                  <div className={ui.tableScroll} style={{ marginTop: 14 }}>
                    <table className={ui.table}>
                      <thead>
                        <tr>
                          <th>Produto</th>
                          <th style={{ width: 120 }}>Qtd. Padrão</th>
                          <th>Observação</th>
                          <th className={ui.alignRight}>Remover</th>
                        </tr>
                      </thead>
                      <tbody>
                        {itens.map((item) => (
                          <tr key={item.produtoId}>
                            <td>
                              <strong>{item.produtoNome}</strong>
                            </td>
                            <td>
                              <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
                                <input
                                  type="number"
                                  min={item.fracionavel ? "0.001" : "1"}
                                  step={item.fracionavel ? "any" : "1"}
                                  className={ui.formControl}
                                  value={item.quantidadePadrao}
                                  onChange={(e) =>
                                    setItens((prev) =>
                                      prev.map((x) =>
                                        x.produtoId === item.produtoId
                                          ? { ...x, quantidadePadrao: e.target.value }
                                          : x
                                      )
                                    )
                                  }
                                />
                                {item.unidadeMedida && (
                                  <span style={{ fontSize: 12, color: "#6B7280", whiteSpace: "nowrap" }}>
                                    {item.unidadeMedida}
                                  </span>
                                )}
                              </div>
                            </td>
                            <td>
                              <input
                                type="text"
                                className={ui.formControl}
                                value={item.observacao}
                                onChange={(e) =>
                                  setItens((prev) =>
                                    prev.map((x) =>
                                      x.produtoId === item.produtoId
                                        ? { ...x, observacao: e.target.value }
                                        : x
                                    )
                                  )
                                }
                              />
                            </td>
                            <td className={ui.alignRight}>
                              <button
                                type="button"
                                className={`${ui.iconBtn} ${ui.iconBtnDanger}`}
                                onClick={() =>
                                  setItens((prev) => prev.filter((x) => x.produtoId !== item.produtoId))
                                }
                              >
                                <SfarIcon name="trash" size={13} />
                              </button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
              <div className={ui.modalFooter}>
                <SfarButton variant="secondary" icon="close" onClick={() => setModalOpen(false)}>
                  Cancelar
                </SfarButton>
                <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
                  {isSubmitting ? "Salvando..." : "Salvar Modelo"}
                </SfarButton>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmModal
        open={Boolean(confirmExcluir)}
        title="Excluir modelo de kit"
        description={`Deseja excluir definitivamente o modelo "${confirmExcluir?.nome || ""}"?`}
        confirmLabel="Excluir"
        danger
        isSubmitting={isSubmitting}
        onClose={() => setConfirmExcluir(null)}
        onConfirm={handleConfirmarExclusao}
      />
    </>
  );
}

export default ModelosKitManager;
