import api from "../../../../common/http-common-back";

export async function listarMedicosSfar(termo = "") {
  const params = {};
  if (termo && termo.trim()) {
    params.termo = termo.trim();
  }
  const response = await api.get("/sfar/medicos", { params });
  return response.data;
}

export async function cadastrarMedicoSfar(payload) {
  const response = await api.post("/sfar/medicos", payload);
  return response.data;
}

export async function redefinirSenhaMedicoSfar(id, novaSenha) {
  await api.post(`/sfar/medicos/${id}/redefinir-senha`, { novaSenha });
}

export async function alterarEscopoAcessoMedicoSfar(id, somenteFarmacia) {
  const response = await api.patch(`/sfar/medicos/${id}/escopo-acesso`, {
    somenteFarmacia: Boolean(somenteFarmacia),
  });
  return response.data;
}

export async function consultarEscopoContaSfar() {
  const response = await api.get("/sfar/conta/escopo");
  return response.data;
}
