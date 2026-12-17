import api from "../../../../common/http-common-back";

export async function listarNotasEntrada(filtros = {}) {
  const params = {};
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.fornecedorId) params.fornecedorId = filtros.fornecedorId;
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  const response = await api.get("/sfar/notas-entrada", { params });
  return response.data;
}

export async function buscarNotaEntradaPorId(id) {
  const response = await api.get(`/sfar/notas-entrada/${id}`);
  return response.data;
}

export async function atualizarCabecalhoNotaEntrada(id, payload) {
  const response = await api.patch(`/sfar/notas-entrada/${id}`, payload);
  return response.data;
}

export async function registrarNotaEntrada(dados, arquivoPdf = null) {
  const formData = new FormData();
  formData.append(
    "dados",
    new Blob([JSON.stringify(dados)], { type: "application/json" })
  );
  if (arquivoPdf) {
    formData.append("arquivoPdf", arquivoPdf);
  }
  const response = await api.post("/sfar/notas-entrada", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return response.data;
}

export async function anexarPdfNotaEntrada(notaId, arquivoPdf) {
  const formData = new FormData();
  formData.append("arquivoPdf", arquivoPdf);
  const response = await api.post(`/sfar/notas-entrada/${notaId}/pdf`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return response.data;
}

export async function baixarPdfNotaEntradaBlob(notaId) {
  const response = await api.get(`/sfar/notas-entrada/${notaId}/pdf`, {
    responseType: "blob",
  });
  return response.data;
}

export async function listarLotesEstoque(filtros = {}) {
  const params = {};
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.categoria && filtros.categoria.trim()) params.categoria = filtros.categoria.trim();
  if (filtros.situacao) params.situacao = filtros.situacao;
  if (filtros.estoqueBaixo) params.estoqueBaixo = true;
  const response = await api.get("/sfar/estoque/lotes", { params });
  return response.data;
}

export async function listarLotesOciosos(diasSemMovimentacao = 90) {
  const response = await api.get("/sfar/estoque/lotes/ociosos", {
    params: { diasSemMovimentacao },
  });
  return response.data;
}

export async function buscarIndicadoresEstoque() {
  const response = await api.get("/sfar/estoque/indicadores");
  return response.data;
}

export async function listarMovimentacoesEstoque(filtros = {}) {
  const params = {};
  if (filtros.loteId) params.loteId = filtros.loteId;
  if (filtros.produtoId) params.produtoId = filtros.produtoId;
  if (filtros.tipo) params.tipo = filtros.tipo;
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  const response = await api.get("/sfar/estoque/movimentacoes", { params });
  return response.data;
}

export async function registrarEntradaAvulsa(payload) {
  const response = await api.post("/sfar/estoque/lotes/entrada-avulsa", payload);
  return response.data;
}

export async function alterarSituacaoLote(loteId, payload) {
  const response = await api.patch(`/sfar/estoque/lotes/${loteId}/situacao`, payload);
  return response.data;
}

export async function alterarValidadeLote(loteId, payload) {
  const response = await api.patch(`/sfar/estoque/lotes/${loteId}/validade`, payload);
  return response.data;
}

export async function ajustarInventarioLote(loteId, payload) {
  const response = await api.post(`/sfar/estoque/lotes/${loteId}/ajuste-inventario`, payload);
  return response.data;
}

export async function registrarBaixaEspecialLote(loteId, payload) {
  const response = await api.post(`/sfar/estoque/lotes/${loteId}/baixa-especial`, payload);
  return response.data;
}

export async function listarAcessosFisicos(filtros = {}) {
  const params = {};
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  const response = await api.get("/sfar/acessos-fisicos", { params });
  return response.data;
}

export async function registrarAcessoFisico(payload) {
  const response = await api.post("/sfar/acessos-fisicos", payload);
  return response.data;
}

export async function registrarSaidaAcessoFisico(id, payload = {}) {
  const response = await api.patch(`/sfar/acessos-fisicos/${id}/saida`, payload);
  return response.data;
}
