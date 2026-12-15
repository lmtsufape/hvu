import api from "../../../../common/http-common-back";

export async function getMeuPerfilFarmaceutico() {
  const response = await api.get("/sfar/farmaceuticos/me");
  return response.data;
}

export async function completarPrimeiroAcessoFarmaceutico(payload) {
  const response = await api.post("/sfar/farmaceuticos/primeiro-acesso", payload);
  return response.data;
}

export async function listarFarmaceuticos() {
  const response = await api.get("/sfar/farmaceuticos");
  return response.data;
}

export async function buscarFarmaceuticoPorId(id) {
  const response = await api.get(`/sfar/farmaceuticos/${id}`);
  return response.data;
}

export async function cadastrarFarmaceutico(payload) {
  const response = await api.post("/sfar/farmaceuticos", payload);
  return response.data;
}

export async function atualizarFarmaceutico(id, payload) {
  const response = await api.patch(`/sfar/farmaceuticos/${id}`, payload);
  return response.data;
}
