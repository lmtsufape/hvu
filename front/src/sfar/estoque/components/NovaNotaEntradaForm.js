import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import { PageHeader, SfarButton, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import { listarOpcoesFornecedores } from "../../fornecedor/services/fornecedorService";
import FornecedorFormModal from "../../fornecedor/components/FornecedorFormModal";
import { listarOpcoesProdutos } from "../../produto/services/produtoService";
import { registrarNotaEntrada } from "../services/estoqueService";
import {
  getHojeLocalIso,
  formatCurrencyBRL,
  formatQtd,
  parseNumeroDecimal,
  validateNotaEntradaForm,
  buildNotaEntradaPayload,
  validatePdfFile,
  extractApiErrorMessage,
} from "../utils/estoqueUtils";
import { UNIDADES_CONTEUDO_PADRAO } from "../../produto/utils/produtoUtils";

function criarItemVazio() {
  return {
    key: `${Date.now()}-${Math.random().toString(16).slice(2)}`,
    produtoId: "",
    numeroLote: "",
    fabricante: "",
    dataFabricacao: "",
    dataValidade: "",
    quantidade: "1",
    valorUnitarioCompra: "0",
    localizacaoArmazenamento: "",
    conteudoPorUnidade: "",
    unidadeConteudo: "",
  };
}

function NovaNotaEntradaForm() {
  const router = useRouter();
  const hoje = useMemo(() => getHojeLocalIso(), []);

  const [fornecedores, setFornecedores] = useState([]);
  const [produtos, setProdutos] = useState([]);
  const [fornecedorModalOpen, setFornecedorModalOpen] = useState(false);

  const [form, setForm] = useState({
    fornecedorId: "",
    numeroNotaFiscal: "",
    serie: "",
    dataEmissao: hoje,
    dataRecebimento: hoje,
    valorTotal: "",
    processoVinculado: "",
    atesteTecnico: "",
    observacao: "",
  });
  const [itens, setItens] = useState([criarItemVazio()]);
  const [arquivoPdf, setArquivoPdf] = useState(null);
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    Promise.all([
      listarOpcoesFornecedores().catch(() => []),
      listarOpcoesProdutos().catch(() => []),
    ]).then(([forns, prods]) => {
      setFornecedores(Array.isArray(forns) ? forns : []);
      setProdutos(Array.isArray(prods) ? prods : []);
    });
  }, []);

  const somaItens = useMemo(() => {
    return itens.reduce((acc, item) => {
      const q = Number(item.quantidade || 0);
      const v = Number(item.valorUnitarioCompra || 0);
      if (!Number.isFinite(q) || !Number.isFinite(v)) return acc;
      return acc + q * v;
    }, 0);
  }, [itens]);

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) {
      setErrors((prev) => ({ ...prev, [field]: undefined }));
    }
  };

  const handleItemChange = (index, field, value) => {
    setItens((prev) =>
      prev.map((item, idx) => {
        if (idx !== index) return item;
        if (field === "produtoId") {
          const prod = produtos.find((p) => String(p.id) === String(value));
          return {
            ...item,
            produtoId: value,
            conteudoPorUnidade:
              prod?.fracionavel && prod?.conteudoPorUnidade
                ? String(prod.conteudoPorUnidade)
                : "",
            unidadeConteudo:
              prod?.fracionavel && prod?.unidadeConteudo ? prod.unidadeConteudo : "",
          };
        }
        return { ...item, [field]: value };
      })
    );
    if (errors.itens) {
      setErrors((prev) => ({ ...prev, itens: undefined }));
    }
  };

  const handleAddItem = () => {
    if (isSubmitting) return;
    setItens((prev) => [...prev, criarItemVazio()]);
  };

  const handleRemoveItem = (index) => {
    if (isSubmitting) return;
    setItens((prev) => (prev.length > 1 ? prev.filter((_, idx) => idx !== index) : prev));
  };

  const handlePdfSelect = (event) => {
    const file = event.target.files?.[0] || null;
    if (!file) {
      setArquivoPdf(null);
      return;
    }
    const erro = validatePdfFile(file);
    if (erro) {
      setErrors((prev) => ({ ...prev, arquivoPdf: erro }));
      setArquivoPdf(null);
      return;
    }
    setErrors((prev) => ({ ...prev, arquivoPdf: undefined }));
    setArquivoPdf(file);
  };

  const handleFornecedorCriado = async (novo) => {
    const atualizados = await listarOpcoesFornecedores().catch(() => fornecedores);
    setFornecedores(Array.isArray(atualizados) ? atualizados : fornecedores);
    if (novo?.id) {
      handleFieldChange("fornecedorId", String(novo.id));
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) return;

    const formComValor =
      form.valorTotal === "" ? { ...form, valorTotal: somaItens.toFixed(2) } : form;

    const validationErrors = validateNotaEntradaForm(formComValor, itens, arquivoPdf);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      toast.error("Revise os campos obrigatórios destacados antes de salvar.");
      return;
    }

    setIsSubmitting(true);
    try {
      const payload = buildNotaEntradaPayload(formComValor, itens);
      await registrarNotaEntrada(payload, arquivoPdf);
      toast.success("Nota fiscal e lotes registrados no estoque com sucesso.");
      router.push("/sfar/farmaceutico/notas-entrada");
    } catch (error) {
      toast.error(
        extractApiErrorMessage(error, "Não foi possível registrar a nota de entrada.")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <>
      <PageHeader
        icon="fileInvoice"
        title="Nova Nota Fiscal de Entrada"
        subtitle="Cadastre os dados fiscais, anexe o PDF para consulta futura e gere os lotes correspondentes no estoque."
        actions={
          <SfarButton
            variant="secondary"
            icon="arrowLeft"
            disabled={isSubmitting}
            onClick={() => router.push("/sfar/farmaceutico/notas-entrada")}
          >
            Voltar
          </SfarButton>
        }
      />

      <form onSubmit={handleSubmit} noValidate>
        <section
          style={{
            backgroundColor: "#FFFFFF",
            border: "1px solid var(--sfar-border)",
            borderRadius: "var(--sfar-radius-md)",
            padding: 20,
            marginBottom: 20,
            boxShadow: "var(--sfar-shadow-sm)",
          }}
        >
          <h2 style={{ margin: "0 0 16px", fontSize: 16, fontWeight: 700 }}>
            1. Dados da Nota Fiscal
          </h2>

          <div className={ui.formGrid}>
            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <label className={ui.formLabel} htmlFor="nf-fornecedor">
                  Fornecedor <span className={ui.requiredMark}>*</span>
                </label>
                <SfarButton
                  variant="ghost"
                  size="sm"
                  icon="plus"
                  disabled={isSubmitting}
                  onClick={() => setFornecedorModalOpen(true)}
                >
                  Novo Fornecedor
                </SfarButton>
              </div>
              <select
                id="nf-fornecedor"
                className={`${ui.formControl} ${errors.fornecedorId ? ui.formControlError : ""}`}
                value={form.fornecedorId}
                onChange={(e) => handleFieldChange("fornecedorId", e.target.value)}
                disabled={isSubmitting}
              >
                <option value="">Selecione um fornecedor ativo...</option>
                {fornecedores.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.nome} ({f.cnpj})
                  </option>
                ))}
              </select>
              {errors.fornecedorId && (
                <span className={ui.formErrorText}>{errors.fornecedorId}</span>
              )}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="nf-numero">
                Número da NF <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="nf-numero"
                type="text"
                className={`${ui.formControl} ${errors.numeroNotaFiscal ? ui.formControlError : ""}`}
                placeholder="Ex.: NF-2026-0045"
                value={form.numeroNotaFiscal}
                onChange={(e) => handleFieldChange("numeroNotaFiscal", e.target.value)}
                maxLength={60}
                disabled={isSubmitting}
              />
              {errors.numeroNotaFiscal && (
                <span className={ui.formErrorText}>{errors.numeroNotaFiscal}</span>
              )}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="nf-serie">
                Série
              </label>
              <input
                id="nf-serie"
                type="text"
                className={ui.formControl}
                placeholder="Ex.: 1"
                value={form.serie}
                onChange={(e) => handleFieldChange("serie", e.target.value)}
                maxLength={20}
                disabled={isSubmitting}
              />
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="nf-emissao">
                Data de Emissão <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="nf-emissao"
                type="date"
                className={`${ui.formControl} ${errors.dataEmissao ? ui.formControlError : ""}`}
                value={form.dataEmissao}
                onChange={(e) => handleFieldChange("dataEmissao", e.target.value)}
                disabled={isSubmitting}
              />
              {errors.dataEmissao && (
                <span className={ui.formErrorText}>{errors.dataEmissao}</span>
              )}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="nf-entrada">
                Data de Entrada <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="nf-entrada"
                type="date"
                className={`${ui.formControl} ${errors.dataRecebimento ? ui.formControlError : ""}`}
                value={form.dataRecebimento}
                onChange={(e) => handleFieldChange("dataRecebimento", e.target.value)}
                disabled={isSubmitting}
              />
              {errors.dataRecebimento && (
                <span className={ui.formErrorText}>{errors.dataRecebimento}</span>
              )}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="nf-valor">
                Valor Total da NF (R$) <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="nf-valor"
                type="number"
                step="0.01"
                min="0"
                className={`${ui.formControl} ${errors.valorTotal ? ui.formControlError : ""}`}
                placeholder={somaItens.toFixed(2)}
                value={form.valorTotal}
                onChange={(e) => handleFieldChange("valorTotal", e.target.value)}
                disabled={isSubmitting}
              />
              {errors.valorTotal && (
                <span className={ui.formErrorText}>{errors.valorTotal}</span>
              )}
            </div>

            <div className={ui.formGroup}>
              <label className={ui.formLabel} htmlFor="nf-processo">
                Processo Vinculado
              </label>
              <input
                id="nf-processo"
                type="text"
                className={ui.formControl}
                placeholder="Ex.: 23000.001245/2026-10"
                value={form.processoVinculado}
                onChange={(e) => handleFieldChange("processoVinculado", e.target.value)}
                maxLength={120}
                disabled={isSubmitting}
              />
            </div>

            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel} htmlFor="nf-ateste">
                Ateste Técnico <span className={ui.requiredMark}>*</span>
              </label>
              <input
                id="nf-ateste"
                type="text"
                className={`${ui.formControl} ${errors.atesteTecnico ? ui.formControlError : ""}`}
                placeholder="Ex.: Recebido e conferido conforme especificações"
                value={form.atesteTecnico}
                onChange={(e) => handleFieldChange("atesteTecnico", e.target.value)}
                maxLength={255}
                disabled={isSubmitting}
              />
              {errors.atesteTecnico && (
                <span className={ui.formErrorText}>{errors.atesteTecnico}</span>
              )}
            </div>

            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel} htmlFor="nf-pdf">
                Arquivo da Nota Fiscal (PDF opcional — apenas armazenamento e visualização)
              </label>
              <input
                id="nf-pdf"
                type="file"
                accept="application/pdf,.pdf"
                className={ui.formControl}
                onChange={handlePdfSelect}
                disabled={isSubmitting}
              />
              {arquivoPdf && (
                <span style={{ fontSize: 12, color: "var(--sfar-primary)" }}>
                  <SfarIcon name="filePdf" size={12} /> {arquivoPdf.name}
                </span>
              )}
              {errors.arquivoPdf && (
                <span className={ui.formErrorText}>{errors.arquivoPdf}</span>
              )}
            </div>

            <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
              <label className={ui.formLabel} htmlFor="nf-obs">
                Observações
              </label>
              <textarea
                id="nf-obs"
                rows={2}
                className={`${ui.formControl} ${ui.formTextarea}`}
                value={form.observacao}
                onChange={(e) => handleFieldChange("observacao", e.target.value)}
                disabled={isSubmitting}
              />
            </div>
          </div>
        </section>

        <section
          style={{
            backgroundColor: "#FFFFFF",
            border: "1px solid var(--sfar-border)",
            borderRadius: "var(--sfar-radius-md)",
            padding: 20,
            marginBottom: 20,
            boxShadow: "var(--sfar-shadow-sm)",
          }}
        >
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              marginBottom: 14,
              flexWrap: "wrap",
              gap: 12,
            }}
          >
            <div>
              <h2 style={{ margin: 0, fontSize: 16, fontWeight: 700 }}>
                2. Itens e Lotes da Nota
              </h2>
              <span style={{ fontSize: 13, color: "var(--sfar-text-secondary)" }}>
                Soma dos itens: <strong>{formatCurrencyBRL(somaItens)}</strong>
              </span>
            </div>
            <SfarButton
              variant="secondary"
              icon="plus"
              disabled={isSubmitting}
              onClick={handleAddItem}
            >
              Adicionar Item
            </SfarButton>
          </div>

          {errors.itens && (
            <p className={ui.formErrorText} style={{ marginBottom: 12 }}>
              {errors.itens}
            </p>
          )}

          <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            {itens.map((item, idx) => {
              const subtotal =
                Number(item.quantidade || 0) * Number(item.valorUnitarioCompra || 0);
              const prodSel = produtos.find((p) => String(p.id) === String(item.produtoId));
              const capNum = parseNumeroDecimal(item.conteudoPorUnidade);
              const qtdNum = Number(item.quantidade || 0);
              const volumeTotal =
                Number.isFinite(capNum) && capNum > 0 && Number.isFinite(qtdNum) && qtdNum > 0
                  ? capNum * qtdNum
                  : null;
              return (
                <div
                  key={item.key}
                  style={{
                    border: "1px solid var(--sfar-border)",
                    borderRadius: "var(--sfar-radius-sm)",
                    padding: 14,
                    backgroundColor: "#FFFFFF",
                  }}
                >
                  <div
                    style={{
                      display: "flex",
                      justifyContent: "space-between",
                      alignItems: "center",
                      marginBottom: 10,
                    }}
                  >
                    <strong style={{ fontSize: 13 }}>
                      Item #{idx + 1} · Subtotal: {formatCurrencyBRL(subtotal)}
                      {volumeTotal
                        ? ` · Total fracionado: ${formatQtd(volumeTotal)} ${
                            item.unidadeConteudo || prodSel?.unidadeConteudo || "mL"
                          }`
                        : ""}
                    </strong>
                    {itens.length > 1 && (
                      <SfarButton
                        variant="danger"
                        size="sm"
                        icon="trash"
                        disabled={isSubmitting}
                        onClick={() => handleRemoveItem(idx)}
                      >
                        Remover
                      </SfarButton>
                    )}
                  </div>

                  <div className={ui.formGrid}>
                    <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                      <label className={ui.formLabel}>
                        Produto <span className={ui.requiredMark}>*</span>
                      </label>
                      <select
                        className={ui.formControl}
                        value={item.produtoId}
                        onChange={(e) => handleItemChange(idx, "produtoId", e.target.value)}
                        disabled={isSubmitting}
                      >
                        <option value="">Selecione um produto ativo...</option>
                        {produtos.map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.codigo} — {p.nome} ({p.unidadeMedida})
                          </option>
                        ))}
                      </select>
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Número do Lote <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        type="text"
                        className={ui.formControl}
                        placeholder="Ex.: L-2026-01"
                        value={item.numeroLote}
                        onChange={(e) => handleItemChange(idx, "numeroLote", e.target.value)}
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Fabricante <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        type="text"
                        className={ui.formControl}
                        placeholder="Ex.: VetPharma"
                        value={item.fabricante}
                        onChange={(e) => handleItemChange(idx, "fabricante", e.target.value)}
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>Data de Fabricação</label>
                      <input
                        type="date"
                        className={ui.formControl}
                        value={item.dataFabricacao}
                        onChange={(e) => handleItemChange(idx, "dataFabricacao", e.target.value)}
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Data de Validade <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        type="date"
                        className={ui.formControl}
                        value={item.dataValidade}
                        onChange={(e) => handleItemChange(idx, "dataValidade", e.target.value)}
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Quantidade <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        type="number"
                        min="1"
                        step="1"
                        className={ui.formControl}
                        value={item.quantidade}
                        onChange={(e) => handleItemChange(idx, "quantidade", e.target.value)}
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Valor Unitário (R$) <span className={ui.requiredMark}>*</span>
                      </label>
                      <input
                        type="number"
                        min="0"
                        step="0.01"
                        className={ui.formControl}
                        value={item.valorUnitarioCompra}
                        onChange={(e) =>
                          handleItemChange(idx, "valorUnitarioCompra", e.target.value)
                        }
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>
                        Conteúdo por {prodSel?.unidadeMedida || "frasco/ampola"}{" "}
                        {prodSel?.fracionavel && <span className={ui.requiredMark}>*</span>}
                      </label>
                      <input
                        type="text"
                        inputMode="decimal"
                        className={ui.formControl}
                        placeholder="Ex.: 10 (para frasco de 10 mL)"
                        value={item.conteudoPorUnidade}
                        onChange={(e) =>
                          handleItemChange(idx, "conteudoPorUnidade", e.target.value)
                        }
                        disabled={isSubmitting}
                      />
                    </div>

                    <div className={ui.formGroup}>
                      <label className={ui.formLabel}>Unidade do conteúdo</label>
                      <input
                        type="text"
                        list="sfar-nf-unidades-conteudo"
                        className={ui.formControl}
                        placeholder="Ex.: mL, mg, g"
                        value={item.unidadeConteudo}
                        onChange={(e) =>
                          handleItemChange(idx, "unidadeConteudo", e.target.value)
                        }
                        disabled={isSubmitting}
                      />
                      <datalist id="sfar-nf-unidades-conteudo">
                        {UNIDADES_CONTEUDO_PADRAO.map((u) => (
                          <option key={u} value={u} />
                        ))}
                      </datalist>
                    </div>

                    <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
                      <label className={ui.formLabel}>Localização de Armazenamento</label>
                      <input
                        type="text"
                        className={ui.formControl}
                        placeholder="Ex.: Prateleira A2, Geladeira 01, Cofre Controlados"
                        value={item.localizacaoArmazenamento}
                        onChange={(e) =>
                          handleItemChange(idx, "localizacaoArmazenamento", e.target.value)
                        }
                        disabled={isSubmitting}
                      />
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </section>

        <div style={{ display: "flex", justifyContent: "flex-end", gap: 12 }}>
          <SfarButton
            variant="secondary"
            onClick={() => router.push("/sfar/farmaceutico/notas-entrada")}
            disabled={isSubmitting}
          >
            Cancelar
          </SfarButton>
          <SfarButton
            type="submit"
            variant="primary"
            icon="check"
            disabled={isSubmitting}
          >
            {isSubmitting ? "Registrando..." : "Salvar Nota e Gerar Lotes"}
          </SfarButton>
        </div>
      </form>

      <FornecedorFormModal
        open={fornecedorModalOpen}
        fornecedorId={null}
        onClose={() => setFornecedorModalOpen(false)}
        onSaved={handleFornecedorCriado}
      />
    </>
  );
}

export default NovaNotaEntradaForm;
