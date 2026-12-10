import api from "../../../../common/http-common-back";

export async function listarProdutos({
  termo,
  ativo,
  categoria,
  controleEspecial,
} = {}) {
  const params = {};
  if (termo !== undefined && termo !== null && String(termo).trim() !== "") {
    params.termo = String(termo).trim();
  }
  if (ativo !== undefined && ativo !== null && ativo !== "") {
    params.ativo = ativo;
  }
  if (categoria !== undefined && categoria !== null && String(categoria).trim() !== "") {
    params.categoria = String(categoria).trim();
  }
  if (controleEspecial !== undefined && controleEspecial !== null && controleEspecial !== "") {
    params.controleEspecial = controleEspecial;
  }

  const response = await api.get("/sfar/produtos", { params });
  return response.data;
}

export async function listarOpcoesProdutos({ controleEspecial } = {}) {
  const params = {};
  if (controleEspecial !== undefined && controleEspecial !== null && controleEspecial !== "") {
    params.controleEspecial = controleEspecial;
  }
  const response = await api.get("/sfar/produtos/opcoes", { params });
  return response.data;
}

export async function buscarProdutoPorId(id) {
  const response = await api.get(`/sfar/produtos/${id}`);
  return response.data;
}

export async function criarProduto(payload) {
  const response = await api.post("/sfar/produtos", payload);
  return response.data;
}

export async function atualizarProduto(id, payload) {
  const response = await api.patch(`/sfar/produtos/${id}`, payload);
  return response.data;
}

export async function alterarStatusProduto(id, ativo) {
  const response = await api.patch(`/sfar/produtos/${id}/ativo`, { ativo });
  return response.data;
}

export async function excluirProduto(id) {
  await api.delete(`/sfar/produtos/${id}`);
}
