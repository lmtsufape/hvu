import api from "../../../../common/http-common-back";

export async function listarFornecedores({ termo, ativo } = {}) {
  const params = {};
  if (termo !== undefined && termo !== null && String(termo).trim() !== "") {
    params.termo = String(termo).trim();
  }
  if (ativo !== undefined && ativo !== null && ativo !== "") {
    params.ativo = ativo;
  }

  const response = await api.get("/sfar/fornecedores", { params });
  return response.data;
}

export async function listarOpcoesFornecedores() {
  const response = await api.get("/sfar/fornecedores/opcoes");
  return response.data;
}

export async function buscarFornecedorPorId(id) {
  const response = await api.get(`/sfar/fornecedores/${id}`);
  return response.data;
}

export async function criarFornecedor(payload) {
  const response = await api.post("/sfar/fornecedores", payload);
  return response.data;
}

export async function atualizarFornecedor(id, payload) {
  const response = await api.patch(`/sfar/fornecedores/${id}`, payload);
  return response.data;
}

export async function alterarStatusFornecedor(id, ativo) {
  const response = await api.patch(`/sfar/fornecedores/${id}/ativo`, { ativo });
  return response.data;
}

export async function excluirFornecedor(id) {
  await api.delete(`/sfar/fornecedores/${id}`);
}
