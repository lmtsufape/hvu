import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import {
  buscarFarmaceuticoPorId,
  cadastrarFarmaceutico,
  atualizarFarmaceutico,
} from "../services/farmaceuticoService";
import {
  formatCpf,
  formatTelefone,
  validateFarmaceuticoForm,
  buildCriarFarmaceuticoPayload,
  buildAtualizarFarmaceuticoPayload,
  extractApiErrorMessage,
} from "../utils/farmaceuticoUtils";

const INITIAL_FORM = {
  nome: "",
  email: "",
  cpf: "",
  telefone: "",
  crf: "",
  senha: "",
};

function FarmaceuticoFormModal({ open, farmaceuticoId, onClose, onSaved }) {
  const isEditing = Boolean(farmaceuticoId);
  const [form, setForm] = useState(INITIAL_FORM);
  const [errors, setErrors] = useState({});
  const [loadingDetalhe, setLoadingDetalhe] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !farmaceuticoId) {
      setForm(INITIAL_FORM);
      setErrors({});
      return;
    }

    let active = true;
    async function loadDetalhe() {
      setLoadingDetalhe(true);
      try {
        const data = await buscarFarmaceuticoPorId(farmaceuticoId);
        if (!active) return;
        setForm({
          nome: data.nome || "",
          email: data.email || "",
          cpf: formatCpf(data.cpf || ""),
          telefone: formatTelefone(data.telefone || ""),
          crf: data.crf || "",
          senha: "",
        });
      } catch (error) {
        toast.error(
          extractApiErrorMessage(
            error,
            "Não foi possível carregar os dados do farmacêutico."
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
  }, [open, farmaceuticoId, onClose]);

  if (!open) return null;

  const handleFieldChange = (field, value) => {
    let nextValue = value;
    if (field === "cpf") nextValue = formatCpf(value);
    if (field === "telefone") nextValue = formatTelefone(value);
    setForm((prev) => ({ ...prev, [field]: nextValue }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateFarmaceuticoForm(form, isEditing);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      const saved = isEditing
        ? await atualizarFarmaceutico(
            farmaceuticoId,
            buildAtualizarFarmaceuticoPayload(form)
          )
        : await cadastrarFarmaceutico(buildCriarFarmaceuticoPayload(form));
      toast.success(
        isEditing
          ? "Dados do farmacêutico atualizados com sucesso."
          : "Farmacêutico cadastrado com sucesso."
      );
      onSaved(saved);
      onClose();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          isEditing
            ? "Erro ao atualizar dados do farmacêutico."
            : "Erro ao cadastrar farmacêutico."
        )
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div
      className={ui.modalBackdrop}
      role="dialog"
      aria-modal="true"
      aria-label={isEditing ? "Editar Farmacêutico" : "Novo Farmacêutico"}
    >
      <div className={ui.modalCard}>
        <div className={ui.modalHeader}>
          <h2 className={ui.modalTitle}>
            <SfarIcon name="doctor" size={18} />
            <span>{isEditing ? "Editar Farmacêutico" : "Novo Farmacêutico"}</span>
          </h2>
          <button
            type="button"
            className={ui.modalClose}
            onClick={onClose}
            disabled={isSubmitting}
            aria-label="Fechar modal"
          >
            <SfarIcon name="close" size={16} />
          </button>
        </div>

        <form onSubmit={handleSubmit} noValidate>
          <div className={ui.modalBody}>
            {loadingDetalhe ? (
              <p className={ui.confirmText}>Carregando dados do farmacêutico...</p>
            ) : (
              <div className={ui.formGrid}>
                <div className={`${ui.fieldGroup} ${ui.fieldGroupFull}`}>
                  <label className={ui.fieldLabel} htmlFor="farma-nome">
                    Nome completo *
                  </label>
                  <input
                    id="farma-nome"
                    type="text"
                    className={`${ui.input} ${errors.nome ? ui.inputError : ""}`}
                    placeholder="Ex.: Dra. Maria Oliveira"
                    value={form.nome}
                    onChange={(e) => handleFieldChange("nome", e.target.value)}
                    maxLength={255}
                    disabled={isSubmitting}
                  />
                  {errors.nome && <span className={ui.errorMessage}>{errors.nome}</span>}
                </div>

                <div className={ui.fieldGroup}>
                  <label className={ui.fieldLabel} htmlFor="farma-crf">
                    Registro CRF *
                  </label>
                  <input
                    id="farma-crf"
                    type="text"
                    className={`${ui.input} ${errors.crf ? ui.inputError : ""}`}
                    placeholder="Ex.: CRF-PE 12345"
                    value={form.crf}
                    onChange={(e) => handleFieldChange("crf", e.target.value)}
                    maxLength={30}
                    disabled={isSubmitting}
                  />
                  {errors.crf && <span className={ui.errorMessage}>{errors.crf}</span>}
                </div>

                <div className={ui.fieldGroup}>
                  <label className={ui.fieldLabel} htmlFor="farma-telefone">
                    Telefone
                  </label>
                  <input
                    id="farma-telefone"
                    type="text"
                    className={ui.input}
                    placeholder="(87) 99999-0000"
                    value={form.telefone}
                    onChange={(e) => handleFieldChange("telefone", e.target.value)}
                    maxLength={30}
                    disabled={isSubmitting}
                  />
                </div>

                <div className={`${ui.fieldGroup} ${ui.fieldGroupFull}`}>
                  <label className={ui.fieldLabel} htmlFor="farma-email">
                    E-mail institucional *
                  </label>
                  <input
                    id="farma-email"
                    type="email"
                    className={`${ui.input} ${errors.email ? ui.inputError : ""}`}
                    placeholder="nome@ufape.edu.br"
                    value={form.email}
                    onChange={(e) => handleFieldChange("email", e.target.value)}
                    maxLength={255}
                    disabled={isSubmitting}
                  />
                  {errors.email && <span className={ui.errorMessage}>{errors.email}</span>}
                </div>

                <div className={ui.fieldGroup}>
                  <label className={ui.fieldLabel} htmlFor="farma-cpf">
                    CPF {!isEditing ? "*" : "(somente leitura)"}
                  </label>
                  <input
                    id="farma-cpf"
                    type="text"
                    className={`${ui.input} ${errors.cpf ? ui.inputError : ""}`}
                    placeholder="000.000.000-00"
                    value={form.cpf}
                    onChange={(e) => handleFieldChange("cpf", e.target.value)}
                    maxLength={20}
                    disabled={isSubmitting || isEditing}
                  />
                  {errors.cpf && <span className={ui.errorMessage}>{errors.cpf}</span>}
                </div>

                {!isEditing && (
                  <div className={ui.fieldGroup}>
                    <label className={ui.fieldLabel} htmlFor="farma-senha">
                      Senha inicial *
                    </label>
                    <input
                      id="farma-senha"
                      type="password"
                      className={`${ui.input} ${errors.senha ? ui.inputError : ""}`}
                      placeholder="Mínimo de 6 caracteres"
                      value={form.senha}
                      onChange={(e) => handleFieldChange("senha", e.target.value)}
                      maxLength={100}
                      disabled={isSubmitting}
                    />
                    {errors.senha && (
                      <span className={ui.errorMessage}>{errors.senha}</span>
                    )}
                  </div>
                )}
              </div>
            )}
          </div>

          <div className={ui.modalFooter}>
            <SfarButton
              variant="secondary"
              onClick={onClose}
              disabled={isSubmitting}
            >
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
                  : "Cadastrar farmacêutico"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default FarmaceuticoFormModal;
