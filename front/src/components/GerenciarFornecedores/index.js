import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import styles from './index.module.css';
import SearchBar from '../SearchBar';
import VoltarButton from '../VoltarButton';
import ExcluirButton from '../ExcluirButton';
import Alert from '../Alert';
import ErrorAlert from '../ErrorAlert';
import {
  deleteFornecedor,
  updateStatusFornecedor,
} from '../../../services/fornecedorService';
import { useFornecedorList } from '../../hooks/useFornecedorList';
import {
  formatCnpj,
  extractApiErrorMessage,
} from '../../utils/fornecedorUtils';

function GerenciarFornecedores() {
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

  const { fornecedores, setFornecedores, loading, error, reload } =
    useFornecedorList({
      termo: debouncedSearch,
      ativo: ativoParam,
      enabled: authLoaded && hasAccess,
    });

  useEffect(() => {
    if (error) {
      setErrorMessage(
        extractApiErrorMessage(error, 'Erro ao carregar fornecedores.')
      );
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

  const handleToggleAtivo = async (fornecedor) => {
    if (!isSecretario || togglingIds[fornecedor.id]) {
      return;
    }

    const novoStatus = !fornecedor.ativo;
    setShowErrorAlert(false);
    setTogglingIds((prev) => ({ ...prev, [fornecedor.id]: true }));

    setFornecedores((prev) =>
      prev.map((item) =>
        item.id === fornecedor.id ? { ...item, ativo: novoStatus } : item
      )
    );

    try {
      const atualizado = await updateStatusFornecedor(fornecedor.id, novoStatus);
      setFornecedores((prev) => {
        const updatedList = prev.map((item) =>
          item.id === fornecedor.id ? atualizado : item
        );
        if (ativoParam !== null) {
          return updatedList.filter((item) => item.ativo === ativoParam);
        }
        return updatedList;
      });
    } catch (err) {
      console.error('Erro ao alterar status do fornecedor:', err);
      setFornecedores((prev) =>
        prev.map((item) =>
          item.id === fornecedor.id
            ? { ...item, ativo: fornecedor.ativo }
            : item
        )
      );
      setErrorMessage(
        extractApiErrorMessage(
          err,
          'Não foi possível atualizar o status do fornecedor.'
        )
      );
      setErrorKey((prev) => prev + 1);
      setShowErrorAlert(true);
    } finally {
      setTogglingIds((prev) => {
        const next = { ...prev };
        delete next[fornecedor.id];
        return next;
      });
    }
  };

  const handleDeleteFornecedor = async (fornecedorId) => {
    setShowErrorAlert(false);
    setShowSuccessAlert(false);
    try {
      await deleteFornecedor(fornecedorId);
      setFornecedores((prev) => prev.filter((item) => item.id !== fornecedorId));
      setSuccessMessage('Fornecedor excluído com sucesso!');
      setShowSuccessAlert(true);
      reload();
    } catch (err) {
      console.error('Erro ao excluir fornecedor:', err);
      setErrorMessage(
        extractApiErrorMessage(
          err,
          'Este fornecedor não pode ser excluído no momento.'
        )
      );
      setErrorKey((prev) => prev + 1);
      setShowErrorAlert(true);
    }
  };

  return (
    <div className={styles.container}>
      <VoltarButton />
      <h1>Gerenciamento de fornecedores</h1>

      <div className={styles.navbar_container}>
        <SearchBar
          placeholder="Buscar por nome, CNPJ, contato ou e-mail"
          onSearchChange={setSearchTerm}
        />

        <select
          aria-label="Filtrar por status do fornecedor"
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
            onClick={() => router.push('/createFornecedor')}
          >
            Adicionar fornecedor
          </button>
        )}
      </div>

      {loading ? (
        <p className={styles.paragrafo}>Carregando fornecedores...</p>
      ) : fornecedores.length === 0 ? (
        <p className={styles.paragrafo}>Nenhum fornecedor encontrado.</p>
      ) : (
        <ul className={styles.list}>
          {fornecedores.map((fornecedor) => (
            <li
              key={fornecedor.id}
              className={`${styles.info_container} ${
                !fornecedor.ativo ? styles.inactive_card : ''
              }`}
            >
              <div className={styles.info_box}>
                <div className={styles.header_line}>
                  <span className={styles.cnpj_badge}>
                    CNPJ: {formatCnpj(fornecedor.cnpj)}
                  </span>
                  <span
                    className={`${styles.status_badge} ${
                      fornecedor.ativo
                        ? styles.status_ativo
                        : styles.status_inativo
                    }`}
                  >
                    {fornecedor.ativo ? 'Ativo' : 'Inativo'}
                  </span>
                </div>

                <h2 className={styles.fornecedor_nome}>{fornecedor.nome}</h2>

                <div className={styles.meta_row}>
                  {fornecedor.contato && (
                    <span>
                      <strong>Contato:</strong> {fornecedor.contato}
                    </span>
                  )}
                  {fornecedor.email && (
                    <span>
                      <strong>E-mail:</strong> {fornecedor.email}
                    </span>
                  )}
                  {!fornecedor.contato && !fornecedor.email && (
                    <span className={styles.sem_info}>
                      Sem contato ou e-mail informado
                    </span>
                  )}
                </div>
              </div>

              {isSecretario && (
                <div className={styles.actions_container}>
                  <div className={styles.toggle_group}>
                    <span className={styles.toggle_label}>
                      {fornecedor.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                    <label
                      className={styles.switch}
                      title={
                        fornecedor.ativo
                          ? 'Inativar fornecedor'
                          : 'Ativar fornecedor'
                      }
                    >
                      <input
                        type="checkbox"
                        aria-label={`Alternar status do fornecedor ${fornecedor.nome}`}
                        checked={Boolean(fornecedor.ativo)}
                        disabled={Boolean(togglingIds[fornecedor.id])}
                        onChange={() => handleToggleAtivo(fornecedor)}
                      />
                      <span className={styles.slider}></span>
                    </label>
                  </div>

                  <div className={styles.button_container}>
                    <button
                      type="button"
                      className={styles.editar_button}
                      onClick={() =>
                        router.push(`/updateFornecedor/${fornecedor.id}`)
                      }
                    >
                      Editar
                    </button>
                    <ExcluirButton
                      itemId={fornecedor.id}
                      onDelete={handleDeleteFornecedor}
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
          message={
            errorMessage || 'Ocorreu um erro ao processar a solicitação.'
          }
          show={showErrorAlert}
        />
      )}
    </div>
  );
}

export default GerenciarFornecedores;
