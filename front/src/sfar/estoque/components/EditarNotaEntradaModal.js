import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import {
  atualizarCabecalhoNotaEntrada,
  buscarNotaEntradaPorId,
} from "../services/estoqueService";
import {
  buildAtualizarNotaEntradaPayload,
  extractApiErrorMessage,
  validateAtualizarNotaEntradaForm,
} from "../utils/estoqueUtils";

const EMPTY_FORM = {
  fornecedorId: "",
  fornecedorNomeAtual: "",
  numeroNotaFiscal: "",
  serie: "",
  dataEmissao: "",
  dataRecebimento: "",
  valorTotal: "",
  processoVinculado: "",
  atesteTecnico: "",
  observacao: "",
};

function EditarNotaEntradaModal({ open, notaId, fornecedores = [], onClose, onSaved }) {
  const [form, setForm] = useState(EMPTY_FORM);
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!open || !notaId) {
      return;
    }
    let active = true;
    setLoading(true);
    setErrors({});
    buscarNotaEntradaPorId(notaId)
      .then((nota) => {
        if (!active) return;
        setForm({
          fornecedorId: nota.fornecedorId != null ? String(nota.fornecedorId) : "",
          fornecedorNomeAtual: nota.fornecedorNome || "",
          numeroNotaFiscal: nota.numeroNotaFiscal || "",
          serie: nota.serie || "",
          dataEmissao: nota.dataEmissao || "",
          dataRecebimento: nota.dataRecebimento || "",
          valorTotal: nota.valorTotal != null ? String(nota.valorTotal) : "",
          processoVinculado: nota.processoVinculado || "",
          atesteTecnico: nota.atesteTecnico || "",
          observacao: nota.observacao || "",
        });
      })
      .catch((error) => {
        if (!active) return;
        toast.error(
          extractApiErrorMessage(error, "Não foi possível carregar os dados da nota fiscal.")
        );
        onClose?.();
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [open, notaId, onClose]);

  if (!open) {
    return null;
  }

  const fornecedorAtualNaLista = fornecedores.some(
    (f) => String(f.id) === String(form.fornecedorId)
  );

  const handleChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    setErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting || loading) return;

    const validationErrors = validateAtualizarNotaEntradaForm(form);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setIsSubmitting(true);
    try {
      const atualizada = await atualizarCabecalhoNotaEntrada(
        notaId,
        buildAtualizarNotaEntradaPayload(form)
      );
      toast.success("Dados da nota fiscal atualizados com sucesso.");
      onSaved?.(atualizada);
      onClose?.();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível atualizar os dados da nota fiscal.")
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
      aria-label="Editar dados da nota fiscal"
    >
      <div className={ui.modalCard} style={{ maxWidth: 680 }}>
        <div className={ui.modalHeader}>
          <h2 className={ui.modalTitle}>
            <SfarIcon name="edit" size={18} />
            <span>Editar Dados da Nota Fiscal</span>
          </h2>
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
            {loading ? (
              <p style={{ color: "var(--sfar-text-muted)" }}>Carregando dados da nota fiscal...</p>
            ) : (
              <>
                <p style={{ fontSize: "0.84rem", color: "var(--sfar-text-muted)", marginBottom: 16 }}>
                  Altere os metadados do cabeçalho da nota fiscal. Para corrigir saldos de lotes já
                  lançados, utilize a opção <strong>Ajuste de Inventário</strong> na Análise de Estoque.
                </p>

                <div className={ui.formGrid}>
                  <div className={`${ui.formField} ${ui.formFieldFull}`}>
                    <label className={ui.formLabel} htmlFor="edit-nf-fornecedor">
                      Fornecedor *
                    </label>
                    <select
                      id="edit-nf-fornecedor"
                      className={`${ui.formInput} ${errors.fornecedorId ? ui.formInputError : ""}`}
                      value={form.fornecedorId}
                      onChange={(e) => handleChange("fornecedorId", e.target.value)}
                    >
                      <option value="">Selecione o fornecedor...</option>
                      {!fornecedorAtualNaLista && form.fornecedorId && (
                        <option value={form.fornecedorId}>
                          {form.fornecedorNomeAtual || `Fornecedor #${form.fornecedorId}`} (atual)
                        </option>
                      )}
                      {fornecedores.map((f) => (
                        <option key={f.id} value={f.id}>
                          {f.nome}
                        </option>
                      ))}
                    </select>
                    {errors.fornecedorId && (
                      <span className={ui.formErrorText}>{errors.fornecedorId}</span>
                    )}
                  </div>

                  <div className={ui.formField}>
                    <label className={ui.formLabel} htmlFor="edit-nf-numero">
                      Número da NF *
                    </label>
                    <input
                      id="edit-nf-numero"
                      type="text"
                      maxLength={60}
                      className={`${ui.formInput} ${errors.numeroNotaFiscal ? ui.formInputError : ""}`}
                      value={form.numeroNotaFiscal}
                      onChange={(e) => handleChange("numeroNotaFiscal", e.target.value)}
                    />
                    {errors.numeroNotaFiscal && (
                      <span className={ui.formErrorText}>{errors.numeroNotaFiscal}</span>
                    )}
                  </div>

                  <div className={ui.formField}>
                    <label className={ui.formLabel} htmlFor="edit-nf-serie">
                      Série
                    </label>
                    <input
                      id="edit-nf-serie"
                      type="text"
                      maxLength={20}
                      className={ui.formInput}
                      value={form.serie}
                      onChange={(e) => handleChange("serie", e.target.value)}
                    />
                  </div>

                  <div className={ui.formField}>
                    <label className={ui.formLabel} htmlFor="edit-nf-emissao">
                      Data de emissão *
                    </label>
                    <input
                      id="edit-nf-emissao"
                      type="date"
                      className={`${ui.formInput} ${errors.dataEmissao ? ui.formInputError : ""}`}
                      value={form.dataEmissao}
                      onChange={(e) => handleChange("dataEmissao", e.target.value)}
                    />
                    {errors.dataEmissao && (
                      <span className={ui.formErrorText}>{errors.dataEmissao}</span>
                    )}
                  </div>

                  <div className={ui.formField}>
                    <label className={ui.formLabel} htmlFor="edit-nf-recebimento">
                      Data de recebimento *
                    </label>
                    <input
                      id="edit-nf-recebimento"
                      type="date"
                      className={`${ui.formInput} ${errors.dataRecebimento ? ui.formInputError : ""}`}
                      value={form.dataRecebimento}
                      onChange={(e) => handleChange("dataRecebimento", e.target.value)}
                    />
                    {errors.dataRecebimento && (
                      <span className={ui.formErrorText}>{errors.dataRecebimento}</span>
                    )}
                  </div>

                  <div className={ui.formField}>
                    <label className={ui.formLabel} htmlFor="edit-nf-valor">
                      Valor total (R$) *
                    </label>
                    <input
                      id="edit-nf-valor"
                      type="number"
                      min="0"
                      step="0.01"
                      className={`${ui.formInput} ${errors.valorTotal ? ui.formInputError : ""}`}
                      value={form.valorTotal}
                      onChange={(e) => handleChange("valorTotal", e.target.value)}
                    />
                    {errors.valorTotal && (
                      <span className={ui.formErrorText}>{errors.valorTotal}</span>
                    )}
                  </div>

                  <div className={ui.formField}>
                    <label className={ui.formLabel} htmlFor="edit-nf-processo">
                      Processo vinculado
                    </label>
                    <input
                      id="edit-nf-processo"
                      type="text"
                      maxLength={120}
                      className={ui.formInput}
                      placeholder="Ex.: 23000.000123/2026-00"
                      value={form.processoVinculado}
                      onChange={(e) => handleChange("processoVinculado", e.target.value)}
                    />
                  </div>

                  <div className={`${ui.formField} ${ui.formFieldFull}`}>
                    <label className={ui.formLabel} htmlFor="edit-nf-ateste">
                      Ateste técnico *
                    </label>
                    <input
                      id="edit-nf-ateste"
                      type="text"
                      maxLength={255}
                      className={`${ui.formInput} ${errors.atesteTecnico ? ui.formInputError : ""}`}
                      value={form.atesteTecnico}
                      onChange={(e) => handleChange("atesteTecnico", e.target.value)}
                    />
                    {errors.atesteTecnico && (
                      <span className={ui.formErrorText}>{errors.atesteTecnico}</span>
                    )}
                  </div>

                  <div className={`${ui.formField} ${ui.formFieldFull}`}>
                    <label className={ui.formLabel} htmlFor="edit-nf-obs">
                      Observações
                    </label>
                    <textarea
                      id="edit-nf-obs"
                      rows={3}
                      maxLength={2000}
                      className={ui.formInput}
                      value={form.observacao}
                      onChange={(e) => handleChange("observacao", e.target.value)}
                    />
                  </div>
                </div>
              </>
            )}
          </div>

          <div className={ui.modalFooter}>
            <SfarButton type="button" variant="secondary" onClick={onClose} disabled={isSubmitting}>
              Cancelar
            </SfarButton>
            <SfarButton
              type="submit"
              variant="primary"
              icon="check"
              disabled={isSubmitting || loading}
            >
              {isSubmitting ? "Salvando..." : "Salvar Alterações"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default EditarNotaEntradaModal;
