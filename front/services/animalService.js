import api from '../common/http-common-back';

  // Função para criar
  export async function createAnimal(animalData) {
    try {
      const response = await api.post('/animal', animalData);
      return response.data;
    } catch (error) {
      throw error;
    }
  }
  
  // Função para buscar todas 
  export async function getAllAnimal(origem = "HVU") {
    try {
      const response = await api.get(`/animal/origem/${origem}`);
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getAnimaisPorOrigem(origem = "HVU") {
    try {
      // Aponta para a nova rota ajustada no Java
      const response = await api.get(`/animal/origem/${origem}/racas`);
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getPacientes(params = {}) {
    try {
      const response = await api.get('/animal/pacientes', { params });
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getAllAnimalTutor() {
    try {
      const response = await api.get('/animal/tutor');
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getAnimalSemRetorno() {
    try {
      const response = await api.get('/animal/semRetorno');
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getAnimalComRetorno() {
    try {
      const response = await api.get('/animal/retorno');
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getRetornoByAnimalId(animalId) {
    try {
      const response = await api.get(`/animal/retorno/${animalId}`);
      return response.data;
    } catch (error) {
      throw error;
    }
  }
  
  // Função para buscar por ID
  export async function getAnimalById(animalId) {
    try {
      const response = await api.get(`/animal/${animalId}`);
      return response.data;
    } catch (error) {
      throw error;
    }
  }

  export async function getAnimalByTutor() {
    try {
      const response = await api.get(`/animal/tutor`);
      return response.data;
    } catch (error) {
      throw error;
    }
  }
  
  // Função para atualizar 
  export async function updateAnimal(animalId, animalData) {
    try {
      const response = await api.patch(`/animal/${animalId}`, animalData);
      return response.data;
    } catch (error) {
      throw error;
    }
  }
  
  // Função para excluir
  export async function deleteAnimal(animalId) {
    try {
      const response = await api.delete(`/animal/${animalId}`);
      return response.data;
    } catch (error) {
      throw error;
    }
  }

// Função para excluir
export async function createAnimalByPatologista(animalData) {
  try {
    const response = await api.post(`/animal/patologista`, animalData);
    return response.data;
  } catch (error) {
    throw error;
  }
}

export async function getConfiguracaoProntuario() {
  try {
    const response = await api.get('/animal/prontuario/valor-inicial');
    return response.data;
  } catch (error) {
    throw error;
  }
}

export async function definirValorInicialProntuario(valorInicial) {
  try {
    const response = await api.post('/animal/prontuario/valor-inicial', {
      valorInicial,
    });
    return response.data;
  } catch (error) {
    throw error;
  }
}
