import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import 'bootstrap/dist/css/bootstrap.min.css';
import styles from './index.module.css';
import VoltarButton from '../VoltarButton';
import { CancelarWhiteButton } from '../WhiteButton';
import Alert from '../Alert';
import ErrorAlert from '../ErrorAlert';
import {
  getFornecedorById,
  updateFornecedor,
} from '../../../services/fornecedorService';
import {
  formatCnpj,
  validateFornecedorForm,
  buildFornecedorPayload,
  extractApiErrorMessage,
} from '../../utils/fornecedorUtils';

function UpdateFornecedor() {
  const router = useRouter();
  const { id } = router.query;

  const [fornecedor, setFornecedor] = useState({
    id: null,
    nome: '',
    cnpj: '',
    contato: '',
    email: '',
    ativo: true,
  });

  const [errors, setErrors] = useState({});
  const [showAlert, setShowAlert] = useState(false);
  const [showErrorAlert, setShowErrorAlert] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [errorKey, setErrorKey] = useState(0);
  const [submitting, setSubmitting] = useState(false);

  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState('');
  const [authLoaded, setAuthLoaded] = useState(false);
  const [loading, setLoading] = useState(true);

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
    if (!authLoaded || !id) {
      return;
    }

    if (!token || !roles.includes('secretario')) {
      setLoading(false);
      return;
    }

    const fetchFornecedor = async () => {
      setLoading(true);
      setShowErrorAlert(false);
      try {
        const data = await getFornecedorById(id);
        setFornecedor({
          id: data.id,
          nome: data.nome || '',
          cnpj: formatCnpj(data.cnpj || ''),
          contato: data.contato || '',
          email: data.email || '',
          ativo: Boolean(data.ativo),
        });
      } catch (error) {
        console.error('Erro ao buscar fornecedor:', error);
        setErrorMessage(
          extractApiErrorMessage(error, 'Erro ao carregar dados do fornecedor.')
        );
        setErrorKey((prev) => prev + 1);
        setShowErrorAlert(true);
      } finally {
        setLoading(false);
      }
    };

    fetchFornecedor();
  }, [authLoaded, id, token, roles]);

  if (!authLoaded || loading) {
    return <div className={styles.message}>Carregando dados do fornecedor...</div>;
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

  if (!roles.includes('secretario')) {
    return (
      <div className={styles.container}>
        <h3 className={styles.message}>
          Acesso negado: Você não tem permissão para acessar esta página.
        </h3>
      </div>
    );
  }

  const handleFornecedorChange = (event) => {
    const { name, type, checked, value } = event.target;
    const nextValue =
      type === 'checkbox'
        ? checked
        : name === 'cnpj'
        ? formatCnpj(value)
        : value;

    setFornecedor((prev) => ({
      ...prev,
      [name]: nextValue,
    }));

    if (errors[name]) {
      setErrors((prev) => ({ ...prev, [name]: '' }));
    }
  };

  const handleUpdate = async (event) => {
    event.preventDefault();
    const validationErrors = validateFornecedorForm(fornecedor);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setShowErrorAlert(false);
    setSubmitting(true);
    try {
      const payload = buildFornecedorPayload(fornecedor);
      await updateFornecedor(id, payload);
      setShowAlert(true);
    } catch (error) {
      console.error('Erro ao editar fornecedor:', error);
      setErrorMessage(
        extractApiErrorMessage(
          error,
          'Erro ao editar fornecedor, tente novamente.'
        )
      );
      setErrorKey((prev) => prev + 1);
      setShowErrorAlert(true);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className={styles.container}>
      <VoltarButton />
      <h1>Editar fornecedor</h1>
      <form className={styles.inputs_container} onSubmit={handleUpdate} noValidate>
        <div className={styles.inputs_box}>
          <div className="row g-3">
            <div className={`col-md-7 ${styles.col}`}>
              <label htmlFor="nome" className="form-label">
                Nome / Razão social<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="nome"
                type="text"
                name="nome"
                placeholder="Digite o nome do fornecedor"
                className={`form-control ${styles.input} ${
                  errors.nome ? 'is-invalid' : ''
                }`}
                value={fornecedor.nome}
                onChange={handleFornecedorChange}
              />
              {errors.nome && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.nome}
                </div>
              )}
            </div>

            <div className={`col-md-5 ${styles.col}`}>
              <label htmlFor="cnpj" className="form-label">
                CNPJ<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="cnpj"
                type="text"
                name="cnpj"
                inputMode="numeric"
                maxLength={18}
                placeholder="00.000.000/0000-00"
                className={`form-control ${styles.input} ${
                  errors.cnpj ? 'is-invalid' : ''
                }`}
                value={fornecedor.cnpj}
                onChange={handleFornecedorChange}
              />
              {errors.cnpj && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.cnpj}
                </div>
              )}
            </div>
          </div>

          <div className="row g-3">
            <div className={`col-md-6 ${styles.col}`}>
              <label htmlFor="contato" className="form-label">
                Contato
              </label>
              <input
                id="contato"
                type="text"
                name="contato"
                placeholder="Ex.: (87) 99999-9999 ou nome do representante"
                className={`form-control ${styles.input} ${
                  errors.contato ? 'is-invalid' : ''
                }`}
                value={fornecedor.contato}
                onChange={handleFornecedorChange}
              />
              {errors.contato && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.contato}
                </div>
              )}
            </div>

            <div className={`col-md-6 ${styles.col}`}>
              <label htmlFor="email" className="form-label">
                E-mail
              </label>
              <input
                id="email"
                type="email"
                name="email"
                placeholder="contato@fornecedor.com.br"
                className={`form-control ${styles.input} ${
                  errors.email ? 'is-invalid' : ''
                }`}
                value={fornecedor.email}
                onChange={handleFornecedorChange}
              />
              {errors.email && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.email}
                </div>
              )}
            </div>
          </div>

          <div className="row g-3">
            <div className={`col-md-6 ${styles.col} ${styles.toggle_field}`}>
              <label htmlFor="ativo" className="form-label mb-0">
                Status do fornecedor:
              </label>
              <div className={styles.toggle_wrapper}>
                <label className={styles.switch}>
                  <input
                    id="ativo"
                    type="checkbox"
                    name="ativo"
                    checked={fornecedor.ativo}
                    onChange={handleFornecedorChange}
                  />
                  <span className={styles.slider}></span>
                </label>
                <span className={styles.toggle_status_text}>
                  {fornecedor.ativo ? 'Ativo' : 'Inativo'}
                </span>
              </div>
            </div>
          </div>
        </div>

        <div className={styles.button_box}>
          <CancelarWhiteButton />
          <button
            type="submit"
            className={styles.criar_button}
            disabled={submitting}
          >
            {submitting ? 'Salvando...' : 'Salvar'}
          </button>
        </div>
      </form>

      <Alert
        message="Fornecedor editado com sucesso!"
        show={showAlert}
        url="/gerenciarFornecedores"
      />
      {showErrorAlert && (
        <ErrorAlert
          key={errorKey}
          message={
            errorMessage || 'Erro ao editar fornecedor, tente novamente.'
          }
          show={showErrorAlert}
        />
      )}
    </div>
  );
}

export default UpdateFornecedor;
