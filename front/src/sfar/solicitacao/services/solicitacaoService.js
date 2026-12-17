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

export async function listarSetoresSfar() {
  const response = await api.get("/sfar/solicitacoes/setores");
  return response.data;
}

export async function buscarIndicadoresSolicitacoes() {
  const response = await api.get("/sfar/solicitacoes/indicadores");
  return response.data;
}

export async function consultarRestricoesMedico() {
  const response = await api.get("/sfar/solicitacoes/minhas/restricoes");
  return response.data;
}

export async function consultarRestricoesPorMedico(medicoId) {
  const response = await api.get(`/sfar/solicitacoes/medicos/${medicoId}/restricoes`);
  return response.data;
}

export async function listarSolicitacoesDevolviveisMedico() {
  const response = await api.get("/sfar/solicitacoes/minhas/devolviveis");
  return response.data;
}

export async function listarMinhasSolicitacoes(filtros = {}) {
  const params = {};
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.categoria) params.categoria = filtros.categoria;
  if (filtros.status) params.status = filtros.status;
  if (filtros.setor) params.setor = filtros.setor;
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  if (filtros.somenteContingencia) params.somenteContingencia = true;
  if (filtros.somenteDevolucoes) params.somenteDevolucoes = true;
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

export async function abrirSolicitacaoControlados(payload) {
  const response = await api.post("/sfar/solicitacoes/controlados", payload);
  return response.data;
}

export async function abrirSolicitacaoContingencia(payload) {
  const response = await api.post("/sfar/solicitacoes/contingencia", payload);
  return response.data;
}

export async function abrirKitCirurgico(payload) {
  const response = await api.post("/sfar/solicitacoes/kit-cirurgico", payload);
  return response.data;
}

export async function regularizarContingencia(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/regularizar-contingencia`, payload);
  return response.data;
}

export async function registrarDevolucaoMedico(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/registrar-devolucao`, payload);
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
  if (filtros.setor) params.setor = filtros.setor;
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  if (filtros.somenteContingencia) params.somenteContingencia = true;
  if (filtros.somenteDevolucoes) params.somenteDevolucoes = true;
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

export async function autorizarUrgenciaKit(id, payload = {}) {
  const response = await api.post(`/sfar/solicitacoes/${id}/autorizar-urgencia-kit`, payload);
  return response.data;
}

export async function reservarKitSolicitacao(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/reservar-kit`, payload);
  return response.data;
}

export async function liberarReservaKitSolicitacao(id) {
  const response = await api.post(`/sfar/solicitacoes/${id}/liberar-reserva`);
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

export async function prorrogarDevolucaoKitSolicitacao(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/prorrogar-devolucao-kit`, payload);
  return response.data;
}

export async function confirmarEntregaFarmaceutico(id, payload = {}) {
  const response = await api.post(`/sfar/solicitacoes/${id}/confirmar-entrega`, payload);
  return response.data;
}

export async function conferirDevolucaoFarmaceutico(id, payload) {
  const response = await api.post(`/sfar/solicitacoes/${id}/conferir-devolucao`, payload);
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

export async function listarModelosKit(apenasAtivos = true) {
  const response = await api.get("/sfar/modelos-kit", { params: { apenasAtivos } });
  return response.data;
}

export async function criarModeloKit(payload) {
  const response = await api.post("/sfar/modelos-kit", payload);
  return response.data;
}

export async function atualizarModeloKit(id, payload) {
  const response = await api.patch(`/sfar/modelos-kit/${id}`, payload);
  return response.data;
}

export async function alterarStatusModeloKit(id, ativo) {
  const response = await api.patch(`/sfar/modelos-kit/${id}/ativo`, null, {
    params: { ativo },
  });
  return response.data;
}

export async function excluirModeloKit(id) {
  await api.delete(`/sfar/modelos-kit/${id}`);
}
