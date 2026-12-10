import api from "../../../../common/http-common-back";

export async function getMeuPerfilFarmaceutico() {
  const response = await api.get("/sfar/farmaceuticos/me");
  return response.data;
}

export async function listarFarmaceuticos() {
  const response = await api.get("/sfar/farmaceuticos");
  return response.data;
}

export async function cadastrarFarmaceutico(payload) {
  const response = await api.post("/sfar/farmaceuticos", payload);
  return response.data;
}
