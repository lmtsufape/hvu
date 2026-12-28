import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
import { registrarEntradaAvulsa } from "../services/estoqueService";
import {
  validateEntradaAvulsaForm,
  parseNumeroDecimal,
  formatQtd,
  extractApiErrorMessage,
} from "../utils/estoqueUtils";
import { UNIDADES_CONTEUDO_PADRAO } from "../../produto/utils/produtoUtils";

const EMPTY_AVULSA = {
  produtoId: "",
  numeroLote: "",
  fabricante: "",
  dataFabricacao: "",
  dataValidade: "",
  quantidade: "",
  valorUnitarioCompra: "0",
  localizacaoArmazenamento: "",
  motivo: "",
  observacao: "",
  conteudoPorUnidade: "",
  unidadeConteudo: "",
};

function EntradaAvulsaModal({
  open,
  initialProdutoId = "",
  produtosPrecarregados = null,
  onClose,
  onSaved,
}) {
  const [produtosOpcoes, setProdutosOpcoes] = useState([]);
  const [form, setForm] = useState(EMPTY_AVULSA);
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!open) {
      return;
    }
    setForm({
      ...EMPTY_AVULSA,
      produtoId: initialProdutoId ? String(initialProdutoId) : "",
    });
    setErrors({});

    if (Array.isArray(produtosPrecarregados) && produtosPrecarregados.length > 0) {
      setProdutosOpcoes(produtosPrecarregados);
      return;
    }

    let active = true;
    listarOpcoesProdutos()
      .then((data) => {
        if (active) setProdutosOpcoes(Array.isArray(data) ? data : []);
      })
      .catch(() => {
        if (active) setProdutosOpcoes([]);
      });
    return () => {
      active = false;
    };
  }, [open, initialProdutoId, produtosPrecarregados]);

  if (!open) return null;

  const handleChange = (field, value) => {
    if (field === "produtoId") {
      const prod = produtosOpcoes.find((p) => String(p.id) === String(value));
      setForm((prev) => ({
        ...prev,
        produtoId: value,
        conteudoPorUnidade:
          prod?.fracionavel && prod?.conteudoPorUnidade ? String(prod.conteudoPorUnidade) : "",
        unidadeConteudo: prod?.fracionavel && prod?.unidadeConteudo ? prod.unidadeConteudo : "",
      }));
    } else {
      setForm((prev) => ({ ...prev, [field]: value }));
    }
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const validationErrors = validateEntradaAvulsaForm(form);
    setErrors(validationErrors);
    if (Object.keys(validationErrors).length > 0) return;

    setIsSubmitting(true);
    try {
      const capRaw = String(form.conteudoPorUnidade ?? "").trim();
      const cap = capRaw !== "" ? parseNumeroDecimal(capRaw) : null;
      const payload = {
        produtoId: Number(form.produtoId),
        numeroLote: form.numeroLote.trim(),
        fabricante: form.fabricante.trim(),
        dataFabricacao: form.dataFabricacao || null,
        dataValidade: form.dataValidade,
        quantidade: Number(form.quantidade),
        valorUnitarioCompra: Number(Number(form.valorUnitarioCompra).toFixed(2)),
        localizacaoArmazenamento: form.localizacaoArmazenamento.trim() || null,
        motivo: form.motivo.trim(),
        observacao: form.observacao.trim() || null,
      };
      if (cap !== null && Number.isFinite(cap) && cap > 0) {
        payload.conteudoPorUnidade = cap;
        payload.unidadeConteudo = String(form.unidadeConteudo || "").trim() || "mL";
      }
      const criado = await registrarEntradaAvulsa(payload);
      toast.success("Entrada avulsa registrada no estoque com sucesso.");
      if (onSaved) await onSaved(criado);
      onClose();
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível registrar a entrada avulsa.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={ui.modalBackdrop} role="dialog" aria-modal="true" aria-label="Registrar Entrada Avulsa">
      <div className={`${ui.modalDialog} ${ui.modalDialogLg}`}>
        <div className={ui.modalHeader}>
          <div className={ui.modalTitleWrap}>
            <SfarIcon name="plus" size={18} />
            <h2 className={ui.modalTitle}>Registrar Entrada Avulsa (sem Nota Fiscal)</h2>
          </div>
          <button
            type="button"
            className={ui.modalCloseBtn}
            onClick={onClose}
            disabled={isSubmitting}
            aria-label="Fechar modal"
          >
            <SfarIcon name="close" size={16} />
          </button>
        </div>

        <form onSubmit={handleSubmit} noValidate>
          <div className={ui.modalBody}>
            <div className={ui.formGrid}>
              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="avulsa-produto">
                  Produto <span className={ui.requiredMark}>*</span>
                </label>
                <select
                  id="avulsa-produto"
                  className={`${ui.formControl} ${errors.produtoId ? ui.formControlError : ""}`}
                  value={form.produtoId}
                  onChange={(e) => handleChange("produtoId", e.target.value)}
                  disabled={isSubmitting}
                >
                  <option value="">Selecione o produto...</option>
                  {produtosOpcoes.map((prod) => (
                    <option key={prod.id} value={prod.id}>
                      {prod.codigo} — {prod.nome} ({prod.unidadeMedida})
                    </option>
                  ))}
                </select>
                {errors.produtoId && (
                  <span className={ui.formErrorText}>{errors.produtoId}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-lote">
                  Número do Lote <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="avulsa-lote"
                  type="text"
                  className={`${ui.formControl} ${errors.numeroLote ? ui.formControlError : ""}`}
                  value={form.numeroLote}
                  onChange={(e) => handleChange("numeroLote", e.target.value)}
                  placeholder="Ex.: LOT-2026-099"
                  maxLength={80}
                  disabled={isSubmitting}
                />
                {errors.numeroLote && (
                  <span className={ui.formErrorText}>{errors.numeroLote}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-fabricante">
                  Fabricante <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="avulsa-fabricante"
                  type="text"
                  className={`${ui.formControl} ${errors.fabricante ? ui.formControlError : ""}`}
                  value={form.fabricante}
                  onChange={(e) => handleChange("fabricante", e.target.value)}
                  maxLength={160}
                  disabled={isSubmitting}
                />
                {errors.fabricante && (
                  <span className={ui.formErrorText}>{errors.fabricante}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-fabricacao">
                  Data de Fabricação
                </label>
                <input
                  id="avulsa-fabricacao"
                  type="date"
                  className={`${ui.formControl} ${errors.dataFabricacao ? ui.formControlError : ""}`}
                  value={form.dataFabricacao}
                  onChange={(e) => handleChange("dataFabricacao", e.target.value)}
                  disabled={isSubmitting}
                />
                {errors.dataFabricacao && (
                  <span className={ui.formErrorText}>{errors.dataFabricacao}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-validade">
                  Data de Validade <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="avulsa-validade"
                  type="date"
                  className={`${ui.formControl} ${errors.dataValidade ? ui.formControlError : ""}`}
                  value={form.dataValidade}
                  onChange={(e) => handleChange("dataValidade", e.target.value)}
                  disabled={isSubmitting}
                />
                {errors.dataValidade && (
                  <span className={ui.formErrorText}>{errors.dataValidade}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-quantidade">
                  Quantidade <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="avulsa-quantidade"
                  type="number"
                  min="1"
                  step="1"
                  className={`${ui.formControl} ${errors.quantidade ? ui.formControlError : ""}`}
                  value={form.quantidade}
                  onChange={(e) => handleChange("quantidade", e.target.value)}
                  disabled={isSubmitting}
                />
                {errors.quantidade && (
                  <span className={ui.formErrorText}>{errors.quantidade}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-valor">
                  Valor Unitário (R$) <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="avulsa-valor"
                  type="number"
                  min="0"
                  step="0.01"
                  className={`${ui.formControl} ${errors.valorUnitarioCompra ? ui.formControlError : ""}`}
                  value={form.valorUnitarioCompra}
                  onChange={(e) => handleChange("valorUnitarioCompra", e.target.value)}
                  disabled={isSubmitting}
                />
                {errors.valorUnitarioCompra && (
                  <span className={ui.formErrorText}>{errors.valorUnitarioCompra}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-conteudo">
                  Conteúdo por frasco/ampola (opcional)
                </label>
                <input
                  id="avulsa-conteudo"
                  type="text"
                  inputMode="decimal"
                  className={`${ui.formControl} ${
                    errors.conteudoPorUnidade ? ui.formControlError : ""
                  }`}
                  value={form.conteudoPorUnidade}
                  onChange={(e) => handleChange("conteudoPorUnidade", e.target.value)}
                  placeholder="Ex.: 10 (para 10 mL por frasco)"
                  disabled={isSubmitting}
                />
                {errors.conteudoPorUnidade && (
                  <span className={ui.formErrorText}>{errors.conteudoPorUnidade}</span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-un-conteudo">
                  Unidade do conteúdo
                </label>
                <input
                  id="avulsa-un-conteudo"
                  type="text"
                  list="sfar-avulsa-unidades-conteudo"
                  className={ui.formControl}
                  value={form.unidadeConteudo}
                  onChange={(e) => handleChange("unidadeConteudo", e.target.value)}
                  placeholder="Ex.: mL, mg, g"
                  disabled={isSubmitting}
                />
                <datalist id="sfar-avulsa-unidades-conteudo">
                  {UNIDADES_CONTEUDO_PADRAO.map((u) => (
                    <option key={u} value={u} />
                  ))}
                </datalist>
                {Number(form.quantidade) > 0 && parseNumeroDecimal(form.conteudoPorUnidade) > 0 && (
                  <span style={{ fontSize: 12, color: "var(--sfar-primary)" }}>
                    Total: {formatQtd(Number(form.quantidade) * parseNumeroDecimal(form.conteudoPorUnidade))}{" "}
                    {form.unidadeConteudo || "mL"}
                  </span>
                )}
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-localizacao">
                  Localização
                </label>
                <input
                  id="avulsa-localizacao"
                  type="text"
                  className={ui.formControl}
                  value={form.localizacaoArmazenamento}
                  onChange={(e) => handleChange("localizacaoArmazenamento", e.target.value)}
                  placeholder="Ex.: Prateleira A2"
                  maxLength={120}
                  disabled={isSubmitting}
                />
              </div>

              <div className={ui.formGroup}>
                <label className={ui.formLabel} htmlFor="avulsa-motivo">
                  Motivo <span className={ui.requiredMark}>*</span>
                </label>
                <input
                  id="avulsa-motivo"
                  type="text"
                  className={`${ui.formControl} ${errors.motivo ? ui.formControlError : ""}`}
                  value={form.motivo}
                  onChange={(e) => handleChange("motivo", e.target.value)}
                  placeholder="Ex.: Doação institucional ou saldo inicial"
                  maxLength={255}
                  disabled={isSubmitting}
                />
                {errors.motivo && (
                  <span className={ui.formErrorText}>{errors.motivo}</span>
                )}
              </div>

              <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                <label className={ui.formLabel} htmlFor="avulsa-observacao">
                  Observações
                </label>
                <textarea
                  id="avulsa-observacao"
                  className={`${ui.formControl} ${ui.formTextarea}`}
                  value={form.observacao}
                  onChange={(e) => handleChange("observacao", e.target.value)}
                  disabled={isSubmitting}
                />
              </div>
            </div>
          </div>

          <div className={ui.modalFooter}>
            <SfarButton variant="ghost" onClick={onClose} disabled={isSubmitting}>
              Cancelar
            </SfarButton>
            <SfarButton type="submit" variant="primary" icon="check" disabled={isSubmitting}>
              {isSubmitting ? "Registrando..." : "Registrar Entrada"}
            </SfarButton>
          </div>
        </form>
      </div>
    </div>
  );
}

export default EntradaAvulsaModal;
