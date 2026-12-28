import React, { useEffect, useMemo, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import {
  buscarProdutoPorId,
  criarProduto,
  atualizarProduto,
} from "../services/produtoService";
import {
  CATEGORIAS_PADRAO_PRODUTO,
  UNIDADES_PADRAO_PRODUTO,
  UNIDADES_CONTEUDO_PADRAO,
  mergeOpcoesTexto,
  validateProdutoForm,
  buildProdutoPayload,
  extractApiErrorMessage,
} from "../utils/produtoUtils";

const INITIAL_FORM = {
  codigo: "",
  nome: "",
  descricao: "",
  categoria: "",
  unidadeMedida: "",
  valorUnitario: "",
  documentoRegistro: "",
  controleEspecial: false,
  exigeReceituario: false,
  estoqueMinimo: "0",
  estoqueMaximo: "",
  ativo: true,
  fracionavel: false,
  conteudoPorUnidade: "",
  unidadeConteudo: "mL",
};

function ProdutoFormModal({
  open,
  produtoId,
  categoriasExistentes = [],
  unidadesExistentes = [],
  onClose,
  onSaved,
}) {
  const isEditing = Boolean(produtoId);
  const [form, setForm] = useState(INITIAL_FORM);
  const [errors, setErrors] = useState({});
  const [loadingDetalhe, setLoadingDetalhe] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const opcoesCategoria = useMemo(
    () => mergeOpcoesTexto(CATEGORIAS_PADRAO_PRODUTO, categoriasExistentes),
    [categoriasExistentes]
  );

  const opcoesUnidade = useMemo(
    () => mergeOpcoesTexto(UNIDADES_PADRAO_PRODUTO, unidadesExistentes),
    [unidadesExistentes]
  );

  useEffect(() => {
    if (!open) {
      setForm(INITIAL_FORM);
      setErrors({});
      return;
    }

    if (!produtoId) {
      setForm(INITIAL_FORM);
      setErrors({});
      return;
    }

    let active = true;
    async function loadDetalhe() {
      setLoadingDetalhe(true);
      try {
        const data = await buscarProdutoPorId(produtoId);
        if (!active) return;
        setForm({
          codigo: data.codigo || "",
          nome: data.nome || "",
          descricao: data.descricao || "",
          categoria: data.categoria || "",
          unidadeMedida: data.unidadeMedida || "",
          valorUnitario:
            data.valorUnitario !== null && data.valorUnitario !== undefined
              ? String(data.valorUnitario)
              : "",
          documentoRegistro: data.documentoRegistro || "",
          controleEspecial: Boolean(data.controleEspecial),
          exigeReceituario: Boolean(data.exigeReceituario),
          estoqueMinimo:
            data.estoqueMinimo !== null && data.estoqueMinimo !== undefined
              ? String(data.estoqueMinimo)
              : "0",
          estoqueMaximo:
            data.estoqueMaximo !== null && data.estoqueMaximo !== undefined
              ? String(data.estoqueMaximo)
              : "",
          ativo: Boolean(data.ativo),
          fracionavel: Boolean(data.fracionavel),
          conteudoPorUnidade:
            data.conteudoPorUnidade !== null && data.conteudoPorUnidade !== undefined
              ? String(data.conteudoPorUnidade)
              : "",
          unidadeConteudo: data.unidadeConteudo || "mL",
        });
      } catch (error) {
        toast.error(
          extractApiErrorMessage(error, "Não foi possível carregar os dados do produto.")
        );
        onClose();
      } finally {
        if (active) setLoadingDetalhe(false);
      }
    }

    loadDetalhe();
    return () => {
      active = false;
    };
  }, [open, produtoId, onClose]);

  if (!open) return null;

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateProdutoForm(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = buildProdutoPayload(form);
      const saved = isEditing
        ? await atualizarProduto(produtoId, payload)
        : await criarProduto(payload);
      toast.success(
        isEditing ? "Produto atualizado com sucesso." : "Produto cadastrado com sucesso."
      );
      onSaved(saved);
      onClose();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          isEditing ? "Erro ao atualizar produto." : "Erro ao cadastrar produto."
        )
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={ui.modalBackdrop} role="dialog" aria-modal="true">
      <div className={`${ui.modalDialog} ${ui.modalDialogLg}`}>
        <div className={ui.modalHeader}>
          <div className={ui.modalTitleWrap}>
            <SfarIcon name="pills" size={18} />
            <h2 className={ui.modalTitle}>
              {isEditing ? "Editar Produto" : "Novo Produto"}
            </h2>
          </div>
          <button
            type="button"
            className={ui.modalCloseBtn}
            onClick={onClose}
            disabled={isSubmitting}
            aria-label="Fechar"
          >
            <SfarIcon name="close" size={16} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className={ui.modalBody}>
            {loadingDetalhe ? (
              <p>Carregando dados do produto...</p>
            ) : (
              <div className={ui.formGrid}>
                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="produto-codigo">
                    Código<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="produto-codigo"
                    type="text"
                    className={`${ui.formControl} ${errors.codigo ? ui.formControlError : ""}`}
                    placeholder="Ex.: MED-001"
                    value={form.codigo}
                    onChange={(e) => handleFieldChange("codigo", e.target.value)}
                  />
                  {errors.codigo && <span className={ui.formErrorText}>{errors.codigo}</span>}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="produto-categoria">
                    Categoria<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="produto-categoria"
                    type="text"
                    list="sfar-categorias-list"
                    className={`${ui.formControl} ${errors.categoria ? ui.formControlError : ""}`}
                    placeholder="Ex.: Medicamento"
                    value={form.categoria}
                    onChange={(e) => handleFieldChange("categoria", e.target.value)}
                  />
                  <datalist id="sfar-categorias-list">
                    {opcoesCategoria.map((cat) => (
                      <option key={cat} value={cat} />
                    ))}
                  </datalist>
                  {errors.categoria && (
                    <span className={ui.formErrorText}>{errors.categoria}</span>
                  )}
                </div>

                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.formLabel} htmlFor="produto-nome">
                    Nome / Apresentação<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="produto-nome"
                    type="text"
                    className={`${ui.formControl} ${errors.nome ? ui.formControlError : ""}`}
                    placeholder="Ex.: Cloridrato de Tramadol 50mg/mL (Ampola 2mL)"
                    value={form.nome}
                    onChange={(e) => handleFieldChange("nome", e.target.value)}
                  />
                  {errors.nome && <span className={ui.formErrorText}>{errors.nome}</span>}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="produto-unidade">
                    Unidade de Medida<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="produto-unidade"
                    type="text"
                    list="sfar-unidades-list"
                    className={`${ui.formControl} ${
                      errors.unidadeMedida ? ui.formControlError : ""
                    }`}
                    placeholder="Ex.: UN, CX, FR, AMP"
                    value={form.unidadeMedida}
                    onChange={(e) => handleFieldChange("unidadeMedida", e.target.value)}
                  />
                  <datalist id="sfar-unidades-list">
                    {opcoesUnidade.map((un) => (
                      <option key={un} value={un} />
                    ))}
                  </datalist>
                  {errors.unidadeMedida && (
                    <span className={ui.formErrorText}>{errors.unidadeMedida}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="produto-valor">
                    Valor Unitário de Referência (R$)<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="produto-valor"
                    type="text"
                    inputMode="decimal"
                    className={`${ui.formControl} ${
                      errors.valorUnitario ? ui.formControlError : ""
                    }`}
                    placeholder="Ex.: 15,90"
                    value={form.valorUnitario}
                    onChange={(e) => handleFieldChange("valorUnitario", e.target.value)}
                  />
                  {errors.valorUnitario && (
                    <span className={ui.formErrorText}>{errors.valorUnitario}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="produto-min">
                    Estoque Mínimo<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="produto-min"
                    type="number"
                    min="0"
                    step="1"
                    className={`${ui.formControl} ${
                      errors.estoqueMinimo ? ui.formControlError : ""
                    }`}
                    value={form.estoqueMinimo}
                    onChange={(e) => handleFieldChange("estoqueMinimo", e.target.value)}
                  />
                  {errors.estoqueMinimo && (
                    <span className={ui.formErrorText}>{errors.estoqueMinimo}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="produto-max">
                    Estoque Máximo
                  </label>
                  <input
                    id="produto-max"
                    type="number"
                    min="0"
                    step="1"
                    className={`${ui.formControl} ${
                      errors.estoqueMaximo ? ui.formControlError : ""
                    }`}
                    placeholder="Opcional"
                    value={form.estoqueMaximo}
                    onChange={(e) => handleFieldChange("estoqueMaximo", e.target.value)}
                  />
                  {errors.estoqueMaximo && (
                    <span className={ui.formErrorText}>{errors.estoqueMaximo}</span>
                  )}
                </div>

                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.formLabel} htmlFor="produto-doc">
                    Documento de Registro (MAPA / ANVISA)
                  </label>
                  <input
                    id="produto-doc"
                    type="text"
                    className={`${ui.formControl} ${
                      errors.documentoRegistro ? ui.formControlError : ""
                    }`}
                    placeholder="Ex.: MAPA-10421 ou MS-1.0123.0045"
                    value={form.documentoRegistro}
                    onChange={(e) => handleFieldChange("documentoRegistro", e.target.value)}
                  />
                  {errors.documentoRegistro && (
                    <span className={ui.formErrorText}>{errors.documentoRegistro}</span>
                  )}
                </div>

                <label className={ui.checkboxRow}>
                  <input
                    type="checkbox"
                    checked={form.controleEspecial}
                    onChange={(e) => {
                      const checked = e.target.checked;
                      handleFieldChange("controleEspecial", checked);
                      if (checked && !form.exigeReceituario) {
                        handleFieldChange("exigeReceituario", true);
                      }
                    }}
                  />
                  <SfarIcon name="shield" size={14} />
                  <span>Controle Especial</span>
                </label>

                <label className={ui.checkboxRow}>
                  <input
                    type="checkbox"
                    checked={form.exigeReceituario}
                    onChange={(e) => handleFieldChange("exigeReceituario", e.target.checked)}
                  />
                  <SfarIcon name="filePrescription" size={14} />
                  <span>Exige Receituário na Dispensação</span>
                </label>

                <label className={`${ui.checkboxRow} ${ui.formGroupFull}`}>
                  <input
                    type="checkbox"
                    checked={form.fracionavel}
                    onChange={(e) => {
                      const checked = e.target.checked;
                      handleFieldChange("fracionavel", checked);
                      if (checked && !form.unidadeConteudo) {
                        handleFieldChange("unidadeConteudo", "mL");
                      }
                    }}
                  />
                  <SfarIcon name="pills" size={14} />
                  <span>
                    Controle fracionado por volume/conteúdo do frasco/ampola (ex.: 10 mL por frasco)
                  </span>
                </label>

                {form.fracionavel && (
                  <>
                    <div className={ui.formGroup}>
                      <label className={ui.formLabel} htmlFor="produto-conteudo-unidade">
                        Conteúdo padrão por {form.unidadeMedida || "frasco/ampola"}
                        <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        id="produto-conteudo-unidade"
                        type="text"
                        inputMode="decimal"
                        className={`${ui.formControl} ${
                          errors.conteudoPorUnidade ? ui.formControlError : ""
                        }`}
                        placeholder="Ex.: 10 (para 10 mL)"
                        value={form.conteudoPorUnidade}
                        onChange={(e) =>
                          handleFieldChange("conteudoPorUnidade", e.target.value)
                        }
                      />
                      {errors.conteudoPorUnidade && (
                        <span className={ui.formErrorText}>
                          {errors.conteudoPorUnidade}
                        </span>
                      )}
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel} htmlFor="produto-unidade-conteudo">
                        Unidade do conteúdo fracionado
                        <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        id="produto-unidade-conteudo"
                        type="text"
                        list="sfar-unidades-conteudo-list"
                        className={`${ui.formControl} ${
                          errors.unidadeConteudo ? ui.formControlError : ""
                        }`}
                        placeholder="Ex.: mL, mg, g"
                        value={form.unidadeConteudo}
                        onChange={(e) =>
                          handleFieldChange("unidadeConteudo", e.target.value)
                        }
                      />
                      <datalist id="sfar-unidades-conteudo-list">
                        {UNIDADES_CONTEUDO_PADRAO.map((un) => (
                          <option key={un} value={un} />
                        ))}
                      </datalist>
                      {errors.unidadeConteudo && (
                        <span className={ui.formErrorText}>{errors.unidadeConteudo}</span>
                      )}
                    </div>
                  </>
                )}

                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.formLabel} htmlFor="produto-desc">
                    Descrição / Observações Técnicas
                  </label>
                  <textarea
                    id="produto-desc"
                    className={`${ui.formControl} ${ui.formTextarea} ${
                      errors.descricao ? ui.formControlError : ""
                    }`}
                    placeholder="Detalhes de apresentação, armazenamento ou uso..."
                    value={form.descricao}
                    onChange={(e) => handleFieldChange("descricao", e.target.value)}
                  />
                  {errors.descricao && (
                    <span className={ui.formErrorText}>{errors.descricao}</span>
                  )}
                </div>

                <label className={`${ui.checkboxRow} ${ui.formGroupFull}`}>
                  <input
                    type="checkbox"
                    checked={form.ativo}
                    onChange={(e) => handleFieldChange("ativo", e.target.checked)}
                  />
                  <span>Produto ativo no catálogo</span>
                </label>
              </div>
            )}
          </div>

          <div className={ui.modalFooter}>
            <SfarButton variant="ghost" onClick={onClose} disabled={isSubmitting}>
              Cancelar
            </SfarButton>
            <SfarButton
              type="submit"
              variant="primary"
              icon="check"
              disabled={isSubmitting || loadingDetalhe}
            >
              {isSubmitting
                ? "Salvando..."
                : isEditing
                ? "Salvar alterações"
                : "Cadastrar produto"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default ProdutoFormModal;
