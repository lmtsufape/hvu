import { useState, useEffect, useCallback } from 'react';
import { getAllFornecedor } from '../../services/fornecedorService';

export function useFornecedorList({ termo = '', ativo = null, enabled = true } = {}) {
  const [fornecedores, setFornecedores] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchFornecedores = useCallback(async () => {
    if (!enabled) {
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const data = await getAllFornecedor({
        termo,
        ativo: typeof ativo === 'boolean' ? ativo : undefined,
      });
      setFornecedores(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, [termo, ativo, enabled]);

  useEffect(() => {
    fetchFornecedores();
  }, [fetchFornecedores]);

  return { fornecedores, setFornecedores, loading, error, reload: fetchFornecedores };
}
