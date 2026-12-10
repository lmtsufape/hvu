import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import styles from './index.module.css';
import SearchBar from '../SearchBar';
import VoltarButton from '../VoltarButton';
import ExcluirButton from '../ExcluirButton';
import Alert from '../Alert';
import ErrorAlert from '../ErrorAlert';
import { deleteProduto, updateStatusProduto } from '../../../services/produtoService';
import { useProdutoList } from '../../hooks/useProdutoList';
import { formatCurrencyBRL, extractApiErrorMessage } from '../../utils/produtoUtils';

function GerenciarProdutos() {
  const router = useRouter();

  const [searchTerm, setSearchTerm] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('todos');
  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState('');
  const [authLoaded, setAuthLoaded] = useState(false);

  const [togglingIds, setTogglingIds] = useState({});
  const [showSuccessAlert, setShowSuccessAlert] = useState(false);
  const [successMessage, setSuccessMessage] = useState('');
  const [showErrorAlert, setShowErrorAlert] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [errorKey, setErrorKey] = useState(0);

  useEffect(() => {
    if (typeof window !== 'undefined') {
      const storedToken = localStorage.getItem('token');
      const storedRoles = JSON.parse(localStorage.getItem('roles'));
      setToken(storedToken || '');
      setRoles(Array.isArray(storedRoles) ? storedRoles : []);
      setAuthLoaded(true);
    }
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(searchTerm);
    }, 300);
    return () => clearTimeout(timer);
  }, [searchTerm]);

  const isSecretario = roles.includes('secretario');
  const isMedico = roles.includes('medico');
  const hasAccess = Boolean(token) && (isSecretario || isMedico);

  const ativoParam =
    statusFilter === 'ativos' ? true : statusFilter === 'inativos' ? false : null;

  const { produtos, setProdutos, loading, error, reload } = useProdutoList({
    termo: debouncedSearch,
    ativo: ativoParam,
    enabled: authLoaded && hasAccess,
  });

  useEffect(() => {
    if (error) {
      setErrorMessage(extractApiErrorMessage(error, 'Erro ao carregar produtos.'));
      setErrorKey((prev) => prev + 1);
      setShowErrorAlert(true);
    }
  }, [error]);

  if (!authLoaded) {
    return <div className={styles.message}>Carregando dados do usuário...</div>;
  }

  if (!token) {
    return (
      <div className={styles.container}>
        <h3 className={styles.message}>
          Acesso negado: Faça login para acessar esta página.
        </h3>
      </div>
    );
  }

  if (!isSecretario && !isMedico) {
    return (
      <div className={styles.container}>
        <h3 className={styles.message}>
          Acesso negado: Você não tem permissão para acessar esta página.
        </h3>
      </div>
    );
  }

  const handleToggleAtivo = async (produto) => {
    if (!isSecretario || togglingIds[produto.id]) {
      return;
    }

    const novoStatus = !produto.ativo;
    setShowErrorAlert(false);
    setTogglingIds((prev) => ({ ...prev, [produto.id]: true }));

    setProdutos((prev) =>
      prev.map((item) =>
        item.id === produto.id ? { ...item, ativo: novoStatus } : item
      )
    );

    try {
      const atualizado = await updateStatusProduto(produto.id, novoStatus);
      setProdutos((prev) => {
        const updatedList = prev.map((item) =>
          item.id === produto.id ? atualizado : item
        );
        if (ativoParam !== null) {
          return updatedList.filter((item) => item.ativo === ativoParam);
        }
        return updatedList;
      });
    } catch (err) {
      console.error('Erro ao alterar status do produto:', err);
      setProdutos((prev) =>
        prev.map((item) =>
          item.id === produto.id ? { ...item, ativo: produto.ativo } : item
        )
      );
      setErrorMessage(
        extractApiErrorMessage(
          err,
          'Não foi possível atualizar o status do produto.'
        )
      );
      setErrorKey((prev) => prev + 1);
      setShowErrorAlert(true);
    } finally {
      setTogglingIds((prev) => {
        const next = { ...prev };
        delete next[produto.id];
        return next;
      });
    }
  };

  const handleDeleteProduto = async (produtoId) => {
    setShowErrorAlert(false);
    setShowSuccessAlert(false);
    try {
      await deleteProduto(produtoId);
      setProdutos((prev) => prev.filter((item) => item.id !== produtoId));
      setSuccessMessage('Produto excluído com sucesso!');
      setShowSuccessAlert(true);
      reload();
    } catch (err) {
      console.error('Erro ao excluir produto:', err);
      setErrorMessage(
        extractApiErrorMessage(
          err,
          'Este produto não pode ser excluído no momento.'
        )
      );
      setErrorKey((prev) => prev + 1);
      setShowErrorAlert(true);
    }
  };

  return (
    <div className={styles.container}>
      <VoltarButton />
      <h1>Catálogo de produtos</h1>

      <div className={styles.navbar_container}>
        <SearchBar
          placeholder="Buscar por código, nome, categoria ou descrição"
          onSearchChange={setSearchTerm}
        />

        <select
          aria-label="Filtrar por status do produto"
          className={styles.filter_select}
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          <option value="todos">Todos os status</option>
          <option value="ativos">Somente ativos</option>
          <option value="inativos">Somente inativos</option>
        </select>

        {isSecretario && (
          <button
            type="button"
            className={styles.adicionar_button}
            onClick={() => router.push('/createProduto')}
          >
            Adicionar produto
          </button>
        )}
      </div>

      {loading ? (
        <p className={styles.paragrafo}>Carregando produtos...</p>
      ) : produtos.length === 0 ? (
        <p className={styles.paragrafo}>Nenhum produto encontrado.</p>
      ) : (
        <ul className={styles.list}>
          {produtos.map((produto) => (
            <li
              key={produto.id}
              className={`${styles.info_container} ${
                !produto.ativo ? styles.inactive_card : ''
              }`}
            >
              <div className={styles.info_box}>
                <div className={styles.header_line}>
                  <span className={styles.codigo_badge}>{produto.codigo}</span>
                  <span
                    className={`${styles.status_badge} ${
                      produto.ativo ? styles.status_ativo : styles.status_inativo
                    }`}
                  >
                    {produto.ativo ? 'Ativo' : 'Inativo'}
                  </span>
                </div>

                <h2 className={styles.produto_nome}>{produto.nome}</h2>

                <div className={styles.meta_row}>
                  <span>
                    <strong>Categoria:</strong> {produto.categoria}
                  </span>
                  <span>
                    <strong>Unidade:</strong> {produto.unidadeMedida}
                  </span>
                  <span>
                    <strong>Valor unitário:</strong>{' '}
                    {formatCurrencyBRL(produto.valorUnitario)}
                  </span>
                  {produto.documentoRegistro && (
                    <span>
                      <strong>Registro:</strong> {produto.documentoRegistro}
                    </span>
                  )}
                </div>

                {produto.descricao && (
                  <p className={styles.descricao}>{produto.descricao}</p>
                )}
              </div>

              {isSecretario && (
                <div className={styles.actions_container}>
                  <div className={styles.toggle_group}>
                    <span className={styles.toggle_label}>
                      {produto.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                    <label
                      className={styles.switch}
                      title={
                        produto.ativo ? 'Desativar produto' : 'Ativar produto'
                      }
                    >
                      <input
                        type="checkbox"
                        aria-label={`Alternar status do produto ${produto.nome}`}
                        checked={Boolean(produto.ativo)}
                        disabled={Boolean(togglingIds[produto.id])}
                        onChange={() => handleToggleAtivo(produto)}
                      />
                      <span className={styles.slider}></span>
                    </label>
                  </div>

                  <div className={styles.button_container}>
                    <button
                      type="button"
                      className={styles.editar_button}
                      onClick={() => router.push(`/updateProduto/${produto.id}`)}
                    >
                      Editar
                    </button>
                    <ExcluirButton
                      itemId={produto.id}
                      onDelete={handleDeleteProduto}
                    />
                  </div>
                </div>
              )}
            </li>
          ))}
        </ul>
      )}

      <Alert
        message={successMessage}
        show={showSuccessAlert}
        onClose={() => setShowSuccessAlert(false)}
      />
      {showErrorAlert && (
        <ErrorAlert
          key={errorKey}
          message={errorMessage || 'Ocorreu um erro ao processar a solicitação.'}
          show={showErrorAlert}
        />
      )}
    </div>
  );
}

export default GerenciarProdutos;
