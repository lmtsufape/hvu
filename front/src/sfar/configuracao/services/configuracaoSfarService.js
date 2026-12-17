import api from "../../../../common/http-common-back";

export async function buscarConfiguracaoSfar() {
  const response = await api.get("/sfar/configuracoes");
  return response.data;
}

export async function buscarResumoExpedienteSfar() {
  const response = await api.get("/sfar/configuracoes/expediente");
  return response.data;
}

export async function atualizarConfiguracaoSfar(payload) {
  const response = await api.put("/sfar/configuracoes", payload);
  return response.data;
}

export async function restaurarPadroesConfiguracaoSfar() {
  const response = await api.post("/sfar/configuracoes/restaurar-padroes");
  return response.data;
}

export async function listarFeriadosSfar(ano) {
  const params = ano ? { ano } : {};
  const response = await api.get("/sfar/configuracoes/feriados", { params });
  return response.data;
}

export async function cadastrarFeriadoSfar(payload) {
  const response = await api.post("/sfar/configuracoes/feriados", payload);
  return response.data;
}

export async function atualizarFeriadoSfar(id, payload) {
  const response = await api.put(`/sfar/configuracoes/feriados/${id}`, payload);
  return response.data;
}

export async function removerFeriadoSfar(id) {
  await api.delete(`/sfar/configuracoes/feriados/${id}`);
}

export async function executarRotinasSfar() {
  const response = await api.post("/sfar/configuracoes/executar-rotinas");
  return response.data;
}
