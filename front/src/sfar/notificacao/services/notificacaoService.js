import api from "../../../../common/http-common-back";

export async function listarMinhasNotificacoes(filtros = {}) {
  const params = {};
  if (filtros.status) params.status = filtros.status;
  if (filtros.termo && filtros.termo.trim()) params.termo = filtros.termo.trim();
  if (filtros.limite) params.limite = filtros.limite;
  const response = await api.get("/sfar/notificacoes", { params });
  return response.data;
}

export async function contarNotificacoesNaoLidas() {
  const response = await api.get("/sfar/notificacoes/nao-lidas/contador");
  return response.data;
}

export async function marcarNotificacaoComoLida(id) {
  const response = await api.patch(`/sfar/notificacoes/${id}/lida`);
  return response.data;
}

export async function marcarTodasNotificacoesComoLidas() {
  const response = await api.patch("/sfar/notificacoes/ler-todas");
  return response.data;
}
