import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import { cadastrarMedicoSfar } from "../services/medicoSfarService";
import {
  buildCriarMedicoSfarPayload,
  extractApiErrorMessage,
  formatCpf,
  formatTelefone,
  validateMedicoSfarForm,
} from "../utils/medicoSfarUtils";

const INITIAL_VALUES = {
  nome: "",
  crmv: "",
  cpf: "",
  telefone: "",
  email: "",
  senha: "",
  confirmarSenha: "",
  somenteFarmacia: false,
};

function MedicoSfarFormModal({ open, onClose, onSaved }) {
  const [values, setValues] = useState(INITIAL_VALUES);
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (open) {
      setValues(INITIAL_VALUES);
      setErrors({});
      setIsSubmitting(false);
    }
  }, [open]);

  if (!open) {
    return null;
  }

  const handleChange = (field, rawValue) => {
    let nextValue = rawValue;
    if (field === "cpf") {
      nextValue = formatCpf(rawValue);
    } else if (field === "telefone") {
      nextValue = formatTelefone(rawValue);
    }
    setValues((prev) => ({ ...prev, [field]: nextValue }));
    setErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateMedicoSfarForm(values);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      await cadastrarMedicoSfar(buildCriarMedicoSfarPayload(values));
      toast.success("Médico veterinário cadastrado com sucesso.");
      onSaved?.();
      onClose?.();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível cadastrar o médico veterinário.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={ui.modalBackdrop} role="dialog" aria-modal="true" aria-label="Cadastrar médico">
      <div className={`${ui.modalDialog} ${ui.modalDialogLg}`}>
        <div className={ui.modalHeader}>
          <div className={ui.modalTitleWrap}>
            <SfarIcon name="stethoscope" size={18} />
            <h2 className={ui.modalTitle}>Novo Médico / Solicitante SFAR</h2>
          </div>
          <button
            type="button"
            className={ui.modalCloseBtn}
            onClick={onClose}
            aria-label="Fechar modal"
            disabled={isSubmitting}
          >
            <SfarIcon name="close" size={16} />
          </button>
        </div>

        <form onSubmit={handleSubmit} noValidate>
          <div className={ui.modalBody}>
            <div className={ui.formGrid}>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="sfar-med-nome">
                  Nome completo <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-med-nome"
                  type="text"
                  className={`${ui.formControl} ${errors.nome ? ui.formControlError : ""}`}
                  placeholder="Ex.: Dr. João da Silva"
                  value={values.nome}
                  onChange={(e) => handleChange("nome", e.target.value)}
                />
                {errors.nome && <span className={ui.formErrorText}>{errors.nome}</span>}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-med-crmv">
                  CRMV ou SIAPE / Matrícula <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-med-crmv"
                  type="text"
                  className={`${ui.formControl} ${errors.crmv ? ui.formControlError : ""}`}
                  placeholder="Ex.: CRMV-PE 54321 ou SIAPE 1234567"
                  value={values.crmv}
                  onChange={(e) => handleChange("crmv", e.target.value)}
                />
                {errors.crmv && <span className={ui.formErrorText}>{errors.crmv}</span>}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-med-cpf">
                  CPF <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-med-cpf"
                  type="text"
                  className={`${ui.formControl} ${errors.cpf ? ui.formControlError : ""}`}
                  placeholder="000.000.000-00"
                  value={values.cpf}
                  onChange={(e) => handleChange("cpf", e.target.value)}
                />
                {errors.cpf && <span className={ui.formErrorText}>{errors.cpf}</span>}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-med-email">
                  E-mail institucional <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-med-email"
                  type="email"
                  className={`${ui.formControl} ${errors.email ? ui.formControlError : ""}`}
                  placeholder="medico@ufape.edu.br"
                  value={values.email}
                  onChange={(e) => handleChange("email", e.target.value)}
                />
                {errors.email && <span className={ui.formErrorText}>{errors.email}</span>}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-med-telefone">
                  Telefone
                </label>
                <input
                  id="sfar-med-telefone"
                  type="text"
                  className={ui.formControl}
                  placeholder="(87) 99999-9999"
                  value={values.telefone}
                  onChange={(e) => handleChange("telefone", e.target.value)}
                />
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-med-senha">
                  Senha inicial (mínimo 8 caracteres) <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-med-senha"
                  type="password"
                  autoComplete="new-password"
                  className={`${ui.formControl} ${errors.senha ? ui.formControlError : ""}`}
                  placeholder="Digite a senha inicial"
                  value={values.senha}
                  onChange={(e) => handleChange("senha", e.target.value)}
                />
                {errors.senha && <span className={ui.formErrorText}>{errors.senha}</span>}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="sfar-med-confirmar">
                  Confirmar senha <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-med-confirmar"
                  type="password"
                  autoComplete="new-password"
                  className={`${ui.formControl} ${errors.confirmarSenha ? ui.formControlError : ""}`}
                  placeholder="Repita a senha inicial"
                  value={values.confirmarSenha}
                  onChange={(e) => handleChange("confirmarSenha", e.target.value)}
                />
                {errors.confirmarSenha && (
                  <span className={ui.formErrorText}>{errors.confirmarSenha}</span>
                )}
              </div>

              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <span className={ui.formLabel}>Escopo de acesso no sistema</span>
                <label className={ui.checkboxRow} htmlFor="sfar-escopo-completo">
                  <input
                    id="sfar-escopo-completo"
                    type="radio"
                    name="sfarEscopoAcesso"
                    checked={!values.somenteFarmacia}
                    onChange={() => handleChange("somenteFarmacia", false)}
                  />
                  <span>
                    <strong>HVU Completo + Farmácia (SFAR)</strong> — Exibe Agendamentos, Pacientes,
                    Fichas Clínicas e o módulo da Farmácia.
                  </span>
                </label>
                <label className={ui.checkboxRow} htmlFor="sfar-escopo-farmacia">
                  <input
                    id="sfar-escopo-farmacia"
                    type="radio"
                    name="sfarEscopoAcesso"
                    checked={Boolean(values.somenteFarmacia)}
                    onChange={() => handleChange("somenteFarmacia", true)}
                  />
                  <span>
                    <strong>Somente Farmácia (SFAR)</strong> — Oculta Agendamentos e Fichas Clínicas
                    do HVU (ideal para patologistas, residentes ou docentes que só solicitam insumos).
                  </span>
                </label>
              </div>
            </div>
          </div>

          <div className={ui.modalFooter}>
            <SfarButton type="button" variant="secondary" onClick={onClose} disabled={isSubmitting}>
              Cancelar
            </SfarButton>
            <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
              {isSubmitting ? "Cadastrando..." : "Cadastrar"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default MedicoSfarFormModal;
