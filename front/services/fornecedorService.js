import api from '../common/http-common-back';

// Função para criar fornecedor
export async function createFornecedor(fornecedorData) {
  try {
    const response = await api.post('/fornecedor', fornecedorData);
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para listar e pesquisar fornecedores (termo e status ativo opcionais)
export async function getAllFornecedor({ termo, ativo } = {}) {
  try {
    const params = {};
    if (typeof termo === 'string' && termo.trim() !== '') {
      params.termo = termo.trim();
    }
    if (typeof ativo === 'boolean') {
      params.ativo = ativo;
    }

    const response = await api.get('/fornecedor', { params });
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para buscar fornecedor por ID
export async function getFornecedorById(fornecedorId) {
  try {
    const response = await api.get(`/fornecedor/${fornecedorId}`);
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para atualizar fornecedor
export async function updateFornecedor(fornecedorId, fornecedorData) {
  try {
    const response = await api.patch(`/fornecedor/${fornecedorId}`, fornecedorData);
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para ativar/inativar fornecedor via toggle
export async function updateStatusFornecedor(fornecedorId, ativo) {
  try {
    const response = await api.patch(`/fornecedor/${fornecedorId}/ativo`, { ativo });
    return response.data;
  } catch (error) {
    throw error;
  }
}

// Função para excluir fornecedor
export async function deleteFornecedor(fornecedorId) {
  try {
    const response = await api.delete(`/fornecedor/${fornecedorId}`);
    return response.data;
  } catch (error) {
    throw error;
  }
}
