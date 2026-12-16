import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "./SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "./SfarUi";
import { alterarMinhaSenha } from "../../farmaceutico/services/farmaceuticoService";
import {
  validateAlterarPropriaSenhaForm,
  extractApiErrorMessage,
} from "../../medico/utils/medicoSfarUtils";

function AlterarMinhaSenhaModal({ open, onClose }) {
  const [senhaAtual, setSenhaAtual] = useState("");
  const [novaSenha, setNovaSenha] = useState("");
  const [confirmarSenha, setConfirmarSenha] = useState("");
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (open) {
      setSenhaAtual("");
      setNovaSenha("");
      setConfirmarSenha("");
      setErrors({});
      setIsSubmitting(false);
    }
  }, [open]);

  if (!open) {
    return null;
  }

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateAlterarPropriaSenhaForm({
      senhaAtual,
      novaSenha,
      confirmarSenha,
    });
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      await alterarMinhaSenha({ senhaAtual, novaSenha });
      toast.success("Sua senha foi alterada com sucesso.");
      onClose?.();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível alterar sua senha.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={ui.modalBackdrop} role="dialog" aria-modal="true" aria-label="Alterar minha senha">
      <div className={ui.modalDialog}>
        <div className={ui.modalHeader}>
          <div className={ui.modalTitleWrap}>
            <SfarIcon name="lock" size={18} />
            <h2 className={ui.modalTitle}>Alterar Minha Senha</h2>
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
                <label className={ui.formLabel} htmlFor="sfar-own-senha-atual">
                  Senha atual <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-own-senha-atual"
                  type="password"
                  autoComplete="current-password"
                  className={`${ui.formControl} ${errors.senhaAtual ? ui.formControlError : ""}`}
                  placeholder="Digite sua senha atual"
                  value={senhaAtual}
                  onChange={(e) => {
                    setSenhaAtual(e.target.value);
                    setErrors((prev) => ({ ...prev, senhaAtual: undefined }));
                  }}
                />
                {errors.senhaAtual && <span className={ui.formErrorText}>{errors.senhaAtual}</span>}
              </div>

              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="sfar-own-nova-senha">
                  Nova senha (mínimo 8 caracteres) <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-own-nova-senha"
                  type="password"
                  autoComplete="new-password"
                  className={`${ui.formControl} ${errors.novaSenha ? ui.formControlError : ""}`}
                  placeholder="Digite a nova senha"
                  value={novaSenha}
                  onChange={(e) => {
                    setNovaSenha(e.target.value);
                    setErrors((prev) => ({ ...prev, novaSenha: undefined }));
                  }}
                />
                {errors.novaSenha && <span className={ui.formErrorText}>{errors.novaSenha}</span>}
              </div>

              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="sfar-own-confirmar-senha">
                  Confirmar nova senha <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-own-confirmar-senha"
                  type="password"
                  autoComplete="new-password"
                  className={`${ui.formControl} ${errors.confirmarSenha ? ui.formControlError : ""}`}
                  placeholder="Repita a nova senha"
                  value={confirmarSenha}
                  onChange={(e) => {
                    setConfirmarSenha(e.target.value);
                    setErrors((prev) => ({ ...prev, confirmarSenha: undefined }));
                  }}
                />
                {errors.confirmarSenha && (
                  <span className={ui.formErrorText}>{errors.confirmarSenha}</span>
                )}
              </div>
            </div>
          </div>

          <div className={ui.modalFooter}>
            <SfarButton type="button" variant="secondary" onClick={onClose} disabled={isSubmitting}>
              Cancelar
            </SfarButton>
            <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
              {isSubmitting ? "Salvando..." : "Alterar Senha"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default AlterarMinhaSenhaModal;
