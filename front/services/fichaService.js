import api from '../common/http-common-back';

export function normalizeFichaPayload(ficha) {
    if (!ficha || typeof ficha !== 'object') {
        throw new Error("Dados da ficha não informados.");
    }

    if (Object.prototype.hasOwnProperty.call(ficha, 'animal')
        || Object.prototype.hasOwnProperty.call(ficha, 'agendamento')) {
        throw new Error("A ficha deve utilizar apenas animalId.");
    }

    const rawAnimalId = ficha.animalId;
    const animalId = Number(rawAnimalId);
    if (rawAnimalId == null || !Number.isInteger(animalId) || animalId <= 0) {
        throw new Error("ID do animal é obrigatório e deve ser um número positivo.");
    }

    const payload = {
        nome: ficha.nome,
        conteudo: ficha.conteudo,
        dataHora: ficha.dataHora,
        animalId
    };

    return payload;
}

export async function getAllFichas() {
    try {
        const response = await api.get('/ficha');
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function createFicha(ficha) {
    try {
        const payload = normalizeFichaPayload(ficha);
        const response = await api.post('/ficha', payload);
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function getFichaById(fichaId) {
    try {
        const response = await api.get(`/ficha/${fichaId}`);
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function getFichasByAnimalId(animalId) {
    if (!animalId) {
        console.warn("getFichasByAnimalId chamado sem um animalId.");
        return [];
    }
    try {
        const response = await api.get(`/ficha/animal/${animalId}`);
        return response.data;
    } catch (error) {
        console.error(`Erro ao buscar fichas para o animal com id ${animalId}:`, error.response?.data || error.message);
        throw error;
    }
}

export async function updateFicha(formData, fichaId) {
    try {
        if (!Number.isInteger(Number(fichaId)) || Number(fichaId) <= 0) {
            throw new Error("ID da ficha inválido para atualização.");
        }
        const payload = normalizeFichaPayload(formData);
        const response = await api.patch(`/ficha/${fichaId}`, payload);
        return response.data;
    } catch (error) {
        throw error;
    }
}

export async function deleteFicha(fichaId) {
    try {
        const response = await api.delete(`/ficha/${fichaId}`);
        return response.data;
    } catch (error) {
        throw error;
    }
}
