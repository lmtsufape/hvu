import { useState, useEffect, useCallback } from 'react';
import { getAllProduto } from '../../services/produtoService';

export function useProdutoList({ termo = '', ativo = null, enabled = true } = {}) {
  const [produtos, setProdutos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchProdutos = useCallback(async () => {
    if (!enabled) {
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const data = await getAllProduto({
        termo,
        ativo: typeof ativo === 'boolean' ? ativo : undefined,
      });
      setProdutos(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, [termo, ativo, enabled]);

  useEffect(() => {
    fetchProdutos();
  }, [fetchProdutos]);

  return { produtos, setProdutos, loading, error, reload: fetchProdutos };
}
