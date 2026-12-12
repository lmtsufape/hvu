import api from "../../../../common/http-common-back";

export async function obterStatusExpediente() {
  const response = await api.get("/sfar/solicitacoes/expediente");
  return response.data;
}

export async function pesquisarAnimaisSfar(termo = "") {
  const params = {};
  if (termo && termo.trim()) params.termo = termo.trim();
  const response = await api.get("/sfar/solicitacoes/animais", { params });
  return response.data;
}

export async function listarMedicosSfar() {
  const response = await api.get("/sfar/solicitacoes/medicos");
  return response.data;
}

export async function buscarIndicadoresSolicitacoes() {
  const response = await api.get("/sfar/solicitacoes/indicadores");
  return response.data;
}

export async function listarMinhasSolicitacoes(filtros = {}) {
  const params = {};
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.categoria) params.categoria = filtros.categoria;
  if (filtros.status) params.status = filtros.status;
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  const response = await api.get("/sfar/solicitacoes/minhas", { params });
  return response.data;
}

export async function buscarUltimaSolicitacaoParaRepetir(categoria = "GERAL") {
  const response = await api.get("/sfar/solicitacoes/minhas/ultima", {
    params: { categoria },
  });
  return response.data;
}

export async function buscarDetalheSolicitacaoMedico(id) {
  const response = await api.get(`/sfar/solicitacoes/minhas/${id}`);
  return response.data;
}

export async function abrirSolicitacaoGeral(payload) {
  const response = await api.post("/sfar/solicitacoes/geral", payload);
  return response.data;
}

export async function confirmarRecebimentoMedico(id, payload = {}) {
  const response = await api.post(`/sfar/solicitacoes/${id}/confirmar-recebimento`, payload);
  return response.data;
}

export async function cancelarSolicitacaoMedico(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/cancelar-medico`, payload);
  return response.data;
}

export async function listarTodasSolicitacoes(filtros = {}) {
  const params = {};
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.medicoId) params.medicoId = filtros.medicoId;
  if (filtros.categoria) params.categoria = filtros.categoria;
  if (filtros.status) params.status = filtros.status;
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  const response = await api.get("/sfar/solicitacoes", { params });
  return response.data;
}

export async function buscarDetalheSolicitacaoFarmaceutico(id) {
  const response = await api.get(`/sfar/solicitacoes/${id}`);
  return response.data;
}

export async function iniciarAnaliseSolicitacao(id, payload = {}) {
  const response = await api.post(`/sfar/solicitacoes/${id}/iniciar-analise`, payload);
  return response.data;
}

export async function dispensarItensSolicitacao(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/dispensar`, payload);
  return response.data;
}

export async function prorrogarRetiradaSolicitacao(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/prorrogar-retirada`, payload);
  return response.data;
}

export async function confirmarEntregaFarmaceutico(id, payload = {}) {
  const response = await api.post(`/sfar/solicitacoes/${id}/confirmar-entrega`, payload);
  return response.data;
}

export async function cancelarSolicitacaoFarmaceutico(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/cancelar-farmaceutico`, payload);
  return response.data;
}

export async function listarLotesDisponiveisParaDispensacao(produtoId) {
  const params = {};
  if (produtoId) params.produtoId = produtoId;
  const response = await api.get("/sfar/estoque/lotes/disponiveis", { params });
  return response.data;
}
