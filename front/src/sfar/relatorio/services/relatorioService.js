import api from "../../../../common/http-common-back";

export async function buscarRelatorioSolicitacoes(filtros = {}) {
  const params = {};
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  if (filtros.categoria) params.categoria = filtros.categoria;
  if (filtros.status) params.status = filtros.status;
  if (filtros.medicoId) params.medicoId = filtros.medicoId;
  if (filtros.setor) params.setor = filtros.setor;
  if (filtros.somenteContingencia) params.somenteContingencia = true;
  const response = await api.get("/sfar/relatorios/solicitacoes", { params });
  return response.data;
}

export async function buscarRelatorioMovimentacoes(filtros = {}) {
  const params = {};
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  if (filtros.tipoMovimentacao) params.tipoMovimentacao = filtros.tipoMovimentacao;
  if (filtros.produtoId) params.produtoId = filtros.produtoId;
  const response = await api.get("/sfar/relatorios/movimentacoes", { params });
  return response.data;
}

export async function buscarRelatorioDevolucoes(filtros = {}) {
  const params = {};
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  if (filtros.destinacao) params.destinacao = filtros.destinacao;
  if (filtros.medicoId) params.medicoId = filtros.medicoId;
  if (filtros.setor) params.setor = filtros.setor;
  const response = await api.get("/sfar/relatorios/devolucoes", { params });
  return response.data;
}

export async function buscarLivroControlados(filtros = {}) {
  const params = {};
  if (filtros.dataInicio) params.dataInicio = filtros.dataInicio;
  if (filtros.dataFim) params.dataFim = filtros.dataFim;
  if (filtros.produtoId) params.produtoId = filtros.produtoId;
  if (filtros.medicoId) params.medicoId = filtros.medicoId;
  const response = await api.get("/sfar/relatorios/controlados", { params });
  return response.data;
}
