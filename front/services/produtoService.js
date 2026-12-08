import api from '../common/http-common-back';

// Função para criar produto
export async function createProduto(produtoData) {
  try {
    const response = await api.post('/produto', produtoData);
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para listar e pesquisar produtos (termo e status ativo opcionais)
export async function getAllProduto({ termo, ativo } = {}) {
  try {
    const params = {};
    if (typeof termo === 'string' && termo.trim() !== '') {
      params.termo = termo.trim();
    }
    if (typeof ativo === 'boolean') {
      params.ativo = ativo;
    }

    const response = await api.get('/produto', { params });
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para buscar produto por ID
export async function getProdutoById(produtoId) {
  try {
    const response = await api.get(`/produto/${produtoId}`);
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para atualizar produto
export async function updateProduto(produtoId, produtoData) {
  try {
    const response = await api.patch(`/produto/${produtoId}`, produtoData);
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para ativar/desativar produto via toggle
export async function updateStatusProduto(produtoId, ativo) {
  try {
    const response = await api.patch(`/produto/${produtoId}/ativo`, { ativo });
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para excluir produto
export async function deleteProduto(produtoId) {
  try {
    const response = await api.delete(`/produto/${produtoId}`);
    return response.data;
  } catch (error) {
    throw error;
  }
}
