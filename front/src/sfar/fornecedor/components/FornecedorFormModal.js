import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import {
  buscarFornecedorPorId,
  criarFornecedor,
  atualizarFornecedor,
} from "../services/fornecedorService";
import {
  formatCnpj,
  validateFornecedorForm,
  buildFornecedorPayload,
  extractApiErrorMessage,
} from "../utils/fornecedorUtils";

const INITIAL_FORM = {
  nome: "",
  nomeFantasia: "",
  cnpj: "",
  contato: "",
  email: "",
  ativo: true,
};

function FornecedorFormModal({ open, fornecedorId, onClose, onSaved }) {
  const isEditing = Boolean(fornecedorId);
  const [form, setForm] = useState(INITIAL_FORM);
  const [errors, setErrors] = useState({});
  const [loadingDetalhe, setLoadingDetalhe] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!open) {
      setForm(INITIAL_FORM);
      setErrors({});
      return;
    }

    if (!fornecedorId) {
      setForm(INITIAL_FORM);
      setErrors({});
      return;
    }

    let active = true;
    async function loadDetalhe() {
      setLoadingDetalhe(true);
      try {
        const data = await buscarFornecedorPorId(fornecedorId);
        if (!active) return;
        setForm({
          nome: data.nome || "",
          nomeFantasia: data.nomeFantasia || "",
          cnpj: formatCnpj(data.cnpj || ""),
          contato: data.contato || "",
          email: data.email || "",
          ativo: Boolean(data.ativo),
        });
      } catch (error) {
        toast.error(
          extractApiErrorMessage(
            error,
            "Não foi possível carregar os dados do fornecedor."
          )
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
  }, [open, fornecedorId, onClose]);

  if (!open) return null;

  const handleFieldChange = (field, value) => {
    const nextValue = field === "cnpj" ? formatCnpj(value) : value;
    setForm((prev) => ({ ...prev, [field]: nextValue }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateFornecedorForm(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = buildFornecedorPayload(form);
      const saved = isEditing
        ? await atualizarFornecedor(fornecedorId, payload)
        : await criarFornecedor(payload);
      toast.success(
        isEditing
          ? "Fornecedor atualizado com sucesso."
          : "Fornecedor cadastrado com sucesso."
      );
      onSaved(saved);
      onClose();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          isEditing ? "Erro ao atualizar fornecedor." : "Erro ao cadastrar fornecedor."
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
            <SfarIcon name="supplier" size={18} />
            <h2 className={ui.modalTitle}>
              {isEditing ? "Editar Fornecedor" : "Novo Fornecedor"}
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
              <p>Carregando dados do fornecedor...</p>
            ) : (
              <div className={ui.formGrid}>
                <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                  <label className={ui.formLabel} htmlFor="fornecedor-nome">
                    Razão Social / Nome<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="fornecedor-nome"
                    type="text"
                    className={`${ui.formControl} ${errors.nome ? ui.formControlError : ""}`}
                    placeholder="Ex.: Distribuidora FarmaVet Nordeste Ltda"
                    value={form.nome}
                    onChange={(e) => handleFieldChange("nome", e.target.value)}
                  />
                  {errors.nome && <span className={ui.formErrorText}>{errors.nome}</span>}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="fornecedor-fantasia">
                    Nome Fantasia
                  </label>
                  <input
                    id="fornecedor-fantasia"
                    type="text"
                    className={`${ui.formControl} ${
                      errors.nomeFantasia ? ui.formControlError : ""
                    }`}
                    placeholder="Opcional"
                    value={form.nomeFantasia}
                    onChange={(e) => handleFieldChange("nomeFantasia", e.target.value)}
                  />
                  {errors.nomeFantasia && (
                    <span className={ui.formErrorText}>{errors.nomeFantasia}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="fornecedor-cnpj">
                    CNPJ<span className={ui.requiredMark}>*</span>
                  </label>
                  <input
                    id="fornecedor-cnpj"
                    type="text"
                    inputMode="numeric"
                    className={`${ui.formControl} ${errors.cnpj ? ui.formControlError : ""}`}
                    placeholder="00.000.000/0000-00"
                    value={form.cnpj}
                    onChange={(e) => handleFieldChange("cnpj", e.target.value)}
                  />
                  {errors.cnpj && <span className={ui.formErrorText}>{errors.cnpj}</span>}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="fornecedor-contato">
                    Contato / Telefone
                  </label>
                  <input
                    id="fornecedor-contato"
                    type="text"
                    className={`${ui.formControl} ${
                      errors.contato ? ui.formControlError : ""
                    }`}
                    placeholder="Ex.: (87) 3761-2100"
                    value={form.contato}
                    onChange={(e) => handleFieldChange("contato", e.target.value)}
                  />
                  {errors.contato && (
                    <span className={ui.formErrorText}>{errors.contato}</span>
                  )}
                </div>

                <div className={ui.formGroup}>
                  <label className={ui.formLabel} htmlFor="fornecedor-email">
                    E-mail
                  </label>
                  <input
                    id="fornecedor-email"
                    type="email"
                    className={`${ui.formControl} ${errors.email ? ui.formControlError : ""}`}
                    placeholder="contato@fornecedor.com.br"
                    value={form.email}
                    onChange={(e) => handleFieldChange("email", e.target.value)}
                  />
                  {errors.email && <span className={ui.formErrorText}>{errors.email}</span>}
                </div>

                <label className={`${ui.checkboxRow} ${ui.formGroupFull}`}>
                  <input
                    type="checkbox"
                    checked={form.ativo}
                    onChange={(e) => handleFieldChange("ativo", e.target.checked)}
                  />
                  <span>Fornecedor ativo</span>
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
                : "Cadastrar fornecedor"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default FornecedorFormModal;
