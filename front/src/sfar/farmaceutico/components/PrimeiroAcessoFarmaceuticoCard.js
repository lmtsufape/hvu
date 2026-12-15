import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import { completarPrimeiroAcessoFarmaceutico } from "../services/farmaceuticoService";
import {
  formatCpf,
  formatTelefone,
  validatePrimeiroAcessoFarmaceuticoForm,
  buildPrimeiroAcessoFarmaceuticoPayload,
  extractEmailFromJwt,
  extractApiErrorMessage,
} from "../utils/farmaceuticoUtils";

function PrimeiroAcessoFarmaceuticoCard({ onConcluido }) {
  const [form, setForm] = useState({
    nome: "",
    email: "",
    cpf: "",
    telefone: "",
    crf: "",
  });
  const [emailBloqueado, setEmailBloqueado] = useState(false);
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (typeof window === "undefined") return;
    const token = localStorage.getItem("token");
    const emailJwt = extractEmailFromJwt(token);
    if (emailJwt) {
      setForm((prev) => ({ ...prev, email: emailJwt }));
      setEmailBloqueado(true);
    }
  }, []);

  const handleChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validatePrimeiroAcessoFarmaceuticoForm(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      const perfilCriado = await completarPrimeiroAcessoFarmaceutico(
        buildPrimeiroAcessoFarmaceuticoPayload(form)
      );
      toast.success("Cadastro de farmacêutico concluído com sucesso.");
      if (typeof onConcluido === "function") {
        onConcluido(perfilCriado);
      }
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível concluir o cadastro de primeiro acesso.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <>
      <PageHeader
        icon="doctor"
        title="Primeiro Acesso — Farmácia Hospitalar (SFAR)"
        subtitle="Sua conta foi autenticada com o perfil Farmacêutico. Preencha os dados profissionais abaixo para concluir seu vínculo no sistema."
      />

      <div
        style={{
          maxWidth: 720,
          backgroundColor: "#FFFFFF",
          border: "1px solid var(--sfar-border)",
          borderRadius: "var(--sfar-radius-md)",
          padding: 24,
          boxShadow: "var(--sfar-shadow-sm)",
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "flex-start",
            gap: 10,
            padding: "12px 14px",
            borderRadius: "var(--sfar-radius-sm)",
            backgroundColor: "var(--sfar-primary-soft)",
            border: "1px solid var(--sfar-primary-border)",
            color: "var(--sfar-primary)",
            fontSize: 13,
            marginBottom: 20,
          }}
        >
          <SfarIcon name="circleInfo" size={16} />
          <span>
            Este passo é exibido apenas uma vez. Após concluir, todo o painel da SFAR será liberado
            e novos farmacêuticos poderão ser cadastrados diretamente em <strong>Equipe SFAR</strong>.
          </span>
        </div>

        <form onSubmit={handleSubmit} noValidate>
          <div className={ui.formGrid}>
            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel} htmlFor="pa-farma-nome">
                Nome completo <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="pa-farma-nome"
                type="text"
                maxLength={255}
                className={`${ui.formControl} ${errors.nome ? ui.formControlError : ""}`}
                placeholder="Ex.: Dra. Ana Beatriz Silva"
                value={form.nome}
                onChange={(e) => handleChange("nome", e.target.value)}
                disabled={isSubmitting}
              />
              {errors.nome && <span className={ui.formErrorText}>{errors.nome}</span>}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="pa-farma-email">
                E-mail institucional <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="pa-farma-email"
                type="email"
                maxLength={255}
                className={`${ui.formControl} ${errors.email ? ui.formControlError : ""}`}
                placeholder="farmaceutico@ufape.edu.br"
                value={form.email}
                onChange={(e) => handleChange("email", e.target.value)}
                disabled={isSubmitting || emailBloqueado}
              />
              {errors.email && <span className={ui.formErrorText}>{errors.email}</span>}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="pa-farma-crf">
                CRF <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="pa-farma-crf"
                type="text"
                maxLength={30}
                className={`${ui.formControl} ${errors.crf ? ui.formControlError : ""}`}
                placeholder="Ex.: CRF-PE 12345"
                value={form.crf}
                onChange={(e) => handleChange("crf", e.target.value)}
                disabled={isSubmitting}
              />
              {errors.crf && <span className={ui.formErrorText}>{errors.crf}</span>}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="pa-farma-cpf">
                CPF <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="pa-farma-cpf"
                type="text"
                inputMode="numeric"
                className={`${ui.formControl} ${errors.cpf ? ui.formControlError : ""}`}
                placeholder="000.000.000-00"
                value={form.cpf}
                onChange={(e) => handleChange("cpf", formatCpf(e.target.value))}
                disabled={isSubmitting}
              />
              {errors.cpf && <span className={ui.formErrorText}>{errors.cpf}</span>}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="pa-farma-telefone">
                Telefone (opcional)
              </label>
              <input
                id="pa-farma-telefone"
                type="text"
                inputMode="tel"
                className={ui.formControl}
                placeholder="(87) 99999-0000"
                value={form.telefone}
                onChange={(e) => handleChange("telefone", formatTelefone(e.target.value))}
                disabled={isSubmitting}
              />
            </div>
          </div>

          <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 22 }}>
            <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
              {isSubmitting ? "Concluindo cadastro..." : "Concluir Primeiro Acesso"}
            </SfarButton>
          </div>
        </form>
      </div>
    </>
  );
}

export default PrimeiroAcessoFarmaceuticoCard;
