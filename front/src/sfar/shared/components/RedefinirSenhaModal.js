import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "./SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "./SfarUi";
import {
  validateRedefinirSenhaForm,
  extractApiErrorMessage,
} from "../../medico/utils/medicoSfarUtils";

function RedefinirSenhaModal({ open, usuarioNome, usuarioSubtitulo, onConfirm, onClose }) {
  const [novaSenha, setNovaSenha] = useState("");
  const [confirmarSenha, setConfirmarSenha] = useState("");
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (open) {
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

    const validationErrors = validateRedefinirSenhaForm({ novaSenha, confirmarSenha });
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      await onConfirm(novaSenha);
      toast.success(`Senha de ${usuarioNome || "usuário"} redefinida com sucesso.`);
      onClose?.();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível redefinir a senha.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={ui.modalBackdrop} role="dialog" aria-modal="true" aria-label="Redefinir senha">
      <div className={ui.modalDialog}>
        <div className={ui.modalHeader}>
          <div className={ui.modalTitleWrap}>
            <SfarIcon name="key" size={18} />
            <h2 className={ui.modalTitle}>Redefinir Senha</h2>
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
            <p style={{ margin: "0 0 16px" }}>
              Defina uma nova senha de acesso imediato para{" "}
              <strong>{usuarioNome || "este usuário"}</strong>
              {usuarioSubtitulo ? ` (${usuarioSubtitulo})` : ""}. Não depende de envio de e-mail.
            </p>

            <div className={ui.formGrid}>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="sfar-reset-nova-senha">
                  Nova senha (mínimo 8 caracteres) <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-reset-nova-senha"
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
                <label className={ui.formLabel} htmlFor="sfar-reset-confirmar-senha">
                  Confirmar nova senha <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="sfar-reset-confirmar-senha"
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
            <SfarButton type="submit" variant="primary" icon="key" disabled={isSubmitting}>
              {isSubmitting ? "Redefinindo..." : "Redefinir Senha"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default RedefinirSenhaModal;
