import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import 'bootstrap/dist/css/bootstrap.min.css';
import styles from './index.module.css';
import VoltarButton from '../VoltarButton';
import { CancelarWhiteButton } from '../WhiteButton';
import Alert from '../Alert';
import ErrorAlert from '../ErrorAlert';
import { getProdutoById, updateProduto } from '../../../services/produtoService';
import {
  validateProdutoForm,
  buildProdutoPayload,
  extractApiErrorMessage,
} from '../../utils/produtoUtils';

function UpdateProduto() {
  const router = useRouter();
  const { id } = router.query;

  const [produto, setProduto] = useState({
    id: null,
    codigo: '',
    nome: '',
    descricao: '',
    categoria: '',
    unidadeMedida: '',
    valorUnitario: '',
    documentoRegistro: '',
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

    const fetchProduto = async () => {
      setLoading(true);
      setShowErrorAlert(false);
      try {
        const data = await getProdutoById(id);
        setProduto({
          id: data.id,
          codigo: data.codigo || '',
          nome: data.nome || '',
          descricao: data.descricao || '',
          categoria: data.categoria || '',
          unidadeMedida: data.unidadeMedida || '',
          valorUnitario:
            data.valorUnitario !== null && data.valorUnitario !== undefined
              ? String(data.valorUnitario)
              : '',
          documentoRegistro: data.documentoRegistro || '',
          ativo: Boolean(data.ativo),
        });
      } catch (error) {
        console.error('Erro ao buscar produto:', error);
        setErrorMessage(
          extractApiErrorMessage(error, 'Erro ao carregar dados do produto.')
        );
        setErrorKey((prev) => prev + 1);
        setShowErrorAlert(true);
      } finally {
        setLoading(false);
      }
    };

    fetchProduto();
  }, [authLoaded, id, token, roles]);

  if (!authLoaded || loading) {
    return <div className={styles.message}>Carregando dados do produto...</div>;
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

  const handleProdutoChange = (event) => {
    const { name, type, checked, value } = event.target;
    setProduto((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value,
    }));
    if (errors[name]) {
      setErrors((prev) => ({ ...prev, [name]: '' }));
    }
  };

  const handleUpdate = async (event) => {
    event.preventDefault();
    const validationErrors = validateProdutoForm(produto);
    if (Object.keys(validationErrors).length > 0) {
      setErrors(validationErrors);
      return;
    }

    setShowErrorAlert(false);
    setSubmitting(true);
    try {
      const payload = buildProdutoPayload(produto);
      await updateProduto(id, payload);
      setShowAlert(true);
    } catch (error) {
      console.error('Erro ao editar produto:', error);
      setErrorMessage(
        extractApiErrorMessage(error, 'Erro ao editar produto, tente novamente.')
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
      <h1>Editar produto</h1>
      <form className={styles.inputs_container} onSubmit={handleUpdate} noValidate>
        <div className={styles.inputs_box}>
          <div className="row g-3">
            <div className={`col-md-4 ${styles.col}`}>
              <label htmlFor="codigo" className="form-label">
                Código<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="codigo"
                type="text"
                name="codigo"
                placeholder="Ex.: MED-001"
                className={`form-control ${styles.input} ${
                  errors.codigo ? 'is-invalid' : ''
                }`}
                value={produto.codigo}
                onChange={handleProdutoChange}
              />
              {errors.codigo && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.codigo}
                </div>
              )}
            </div>

            <div className={`col-md-8 ${styles.col}`}>
              <label htmlFor="nome" className="form-label">
                Nome<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="nome"
                type="text"
                name="nome"
                placeholder="Digite o nome do produto"
                className={`form-control ${styles.input} ${
                  errors.nome ? 'is-invalid' : ''
                }`}
                value={produto.nome}
                onChange={handleProdutoChange}
              />
              {errors.nome && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.nome}
                </div>
              )}
            </div>
          </div>

          <div className="row g-3">
            <div className={`col-md-4 ${styles.col}`}>
              <label htmlFor="categoria" className="form-label">
                Categoria<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="categoria"
                type="text"
                name="categoria"
                placeholder="Ex.: Medicamento, Insumo"
                className={`form-control ${styles.input} ${
                  errors.categoria ? 'is-invalid' : ''
                }`}
                value={produto.categoria}
                onChange={handleProdutoChange}
              />
              {errors.categoria && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.categoria}
                </div>
              )}
            </div>

            <div className={`col-md-4 ${styles.col}`}>
              <label htmlFor="unidadeMedida" className="form-label">
                Unidade de medida<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="unidadeMedida"
                type="text"
                name="unidadeMedida"
                placeholder="Ex.: UN, CX, FR, ML"
                className={`form-control ${styles.input} ${
                  errors.unidadeMedida ? 'is-invalid' : ''
                }`}
                value={produto.unidadeMedida}
                onChange={handleProdutoChange}
              />
              {errors.unidadeMedida && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.unidadeMedida}
                </div>
              )}
            </div>

            <div className={`col-md-4 ${styles.col}`}>
              <label htmlFor="valorUnitario" className="form-label">
                Valor unitário (R$)<span className={styles.obrigatorio}>*</span>
              </label>
              <input
                id="valorUnitario"
                type="number"
                step="0.01"
                min="0"
                name="valorUnitario"
                placeholder="0.00"
                className={`form-control ${styles.input} ${
                  errors.valorUnitario ? 'is-invalid' : ''
                }`}
                value={produto.valorUnitario}
                onChange={handleProdutoChange}
              />
              {errors.valorUnitario && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.valorUnitario}
                </div>
              )}
            </div>
          </div>

          <div className="row g-3">
            <div className={`col-md-6 ${styles.col}`}>
              <label htmlFor="documentoRegistro" className="form-label">
                Documento de registro
              </label>
              <input
                id="documentoRegistro"
                type="text"
                name="documentoRegistro"
                placeholder="Ex.: Registro MAPA / ANVISA"
                className={`form-control ${styles.input} ${
                  errors.documentoRegistro ? 'is-invalid' : ''
                }`}
                value={produto.documentoRegistro}
                onChange={handleProdutoChange}
              />
              {errors.documentoRegistro && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.documentoRegistro}
                </div>
              )}
            </div>

            <div className={`col-md-6 ${styles.col} ${styles.toggle_field}`}>
              <label htmlFor="ativo" className="form-label mb-0">
                Status do produto:
              </label>
              <div className={styles.toggle_wrapper}>
                <label className={styles.switch}>
                  <input
                    id="ativo"
                    type="checkbox"
                    name="ativo"
                    checked={produto.ativo}
                    onChange={handleProdutoChange}
                  />
                  <span className={styles.slider}></span>
                </label>
                <span className={styles.toggle_status_text}>
                  {produto.ativo ? 'Ativo' : 'Inativo'}
                </span>
              </div>
            </div>
          </div>

          <div className="row">
            <div className={`col ${styles.col}`}>
              <label htmlFor="descricao" className="form-label">
                Descrição
              </label>
              <textarea
                id="descricao"
                rows={3}
                maxLength={1000}
                name="descricao"
                placeholder="Informações adicionais sobre o produto"
                className={`form-control ${styles.input} ${
                  errors.descricao ? 'is-invalid' : ''
                }`}
                value={produto.descricao}
                onChange={handleProdutoChange}
              />
              {errors.descricao && (
                <div className={`invalid-feedback ${styles.error_message}`}>
                  {errors.descricao}
                </div>
              )}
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
        message="Produto editado com sucesso!"
        show={showAlert}
        url="/gerenciarProdutos"
      />
      {showErrorAlert && (
        <ErrorAlert
          key={errorKey}
          message={errorMessage || 'Erro ao editar produto, tente novamente.'}
          show={showErrorAlert}
        />
      )}
    </div>
  );
}

export default UpdateProduto;
