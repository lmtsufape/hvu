import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import InputMask from "react-input-mask";
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import {
  faArrowLeft,
  faCheck,
  faClipboardList,
  faLocationDot,
  faLock,
  faPenToSquare,
  faPlus,
  faSpinner,
  faUser,
} from "@fortawesome/free-solid-svg-icons";
import styles from "./index.module.css";
import { updateUsuario, getUsuarioById } from "../../../services/userService";
import {
  definirValorInicialProntuario,
  getConfiguracaoProntuario,
} from "../../../services/animalService";
import Alert from "../Alert";
import ErrorAlert from "../ErrorAlert";

const EMPTY_ENDERECO = {
  id: null,
  cep: "",
  rua: "",
  estado: "",
  cidade: "",
  numero: "",
  bairro: "",
};

const ALLOWED_ROLES = [
  "secretario",
  "tutor",
  "medico",
  "admin_lapa",
  "patologista",
  "farmaceutico",
];

function validarCPF(cpf) {
  if (!cpf) return false;
  const digits = cpf.replace(/[^\d]+/g, "");
  if (digits.length !== 11 || /^(\d)\1+$/.test(digits)) return false;

  let soma = 0;
  for (let i = 0; i < 9; i++) soma += parseInt(digits.charAt(i), 10) * (10 - i);
  let resto = soma % 11;
  const digito1 = resto < 2 ? 0 : 11 - resto;
  if (digito1 !== parseInt(digits.charAt(9), 10)) return false;

  soma = 0;
  for (let i = 0; i < 10; i++) soma += parseInt(digits.charAt(i), 10) * (11 - i);
  resto = soma % 11;
  const digito2 = resto < 2 ? 0 : 11 - resto;
  return digito2 === parseInt(digits.charAt(10), 10);
}

function validarTelefone(telefone) {
  if (!telefone) return false;
  const numeroLimpo = telefone.replace(/\D/g, "");
  if (numeroLimpo.length < 10 || numeroLimpo.length > 11) return false;

  const ddd = parseInt(numeroLimpo.substring(0, 2), 10);
  const numero = numeroLimpo.substring(2);
  if (ddd < 11 || ddd > 99) return false;
  if (numeroLimpo.length === 11 && numero[0] !== "9") return false;
  if (numeroLimpo.length === 10 && !["2", "3", "4", "5"].includes(numero[0])) return false;
  return true;
}

function UpdateMeuPerfil() {
  const router = useRouter();
  const { id } = router.query;
  const [errors, setErrors] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [savingProntuario, setSavingProntuario] = useState(false);

  const [showAlert, setShowAlert] = useState(false);
  const [showErrorAlert, setShowErrorAlert] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [showProntuarioAlert, setShowProntuarioAlert] = useState(false);
  const [showProntuarioErrorAlert, setShowProntuarioErrorAlert] = useState(false);
  const [prontuarioErrorMessage, setProntuarioErrorMessage] = useState("");
  const [baseProntuario, setBaseProntuario] = useState("");
  const [prontuarioConfigurado, setProntuarioConfigurado] = useState(false);
  const [prontuarioLoading, setProntuarioLoading] = useState(false);
  const [formValidationNotice, setFormValidationNotice] = useState("");

  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState("");
  const [authChecked, setAuthChecked] = useState(false);
  const [loading, setLoading] = useState(true);
  const [hasEndereco, setHasEndereco] = useState(false);

  const [usuario, setUsuario] = useState({
    id: null,
    nome: "",
    email: "",
    cpf: "",
    telefone: "",
    endereco: null,
  });

  useEffect(() => {
    if (typeof window !== "undefined") {
      const storedToken = localStorage.getItem("token") || "";
      let storedRoles = [];
      try {
        const parsed = JSON.parse(localStorage.getItem("roles") || "[]");
        if (Array.isArray(parsed)) storedRoles = parsed;
      } catch {
        storedRoles = [];
      }
      setToken(storedToken);
      setRoles(storedRoles);
      setAuthChecked(true);
    }
  }, []);

  const normalizedRoles = useMemo(
    () => roles.map((r) => String(r || "").toLowerCase()),
    [roles]
  );

  const hasPermission = useMemo(
    () => normalizedRoles.some((r) => ALLOWED_ROLES.includes(r)),
    [normalizedRoles]
  );

  const isLapa =
    normalizedRoles.includes("admin_lapa") ||
    normalizedRoles.includes("patologista");

  const perfilUrl = isLapa ? `/lapa/meuPerfil/${id}` : `/meuPerfil/${id}`;

  useEffect(() => {
    if (!authChecked) return;
    if (!token) {
      setLoading(false);
      return;
    }
    if (!id) return;

    let active = true;
    const fetchData = async () => {
      setShowErrorAlert(false);
      try {
        const usuarioData = await getUsuarioById(id);
        if (!active) return;
        const temEndereco = Boolean(usuarioData?.endereco);
        setHasEndereco(temEndereco);
        const numeroCarregado =
          temEndereco &&
          usuarioData.endereco.numero !== null &&
          usuarioData.endereco.numero !== undefined
            ? String(usuarioData.endereco.numero)
            : "";

        setUsuario({
          id: usuarioData?.id ?? null,
          nome: usuarioData?.nome || "",
          email: usuarioData?.email || "",
          cpf: usuarioData?.cpf || "",
          telefone: usuarioData?.telefone || "",
          endereco: temEndereco
            ? {
                id: usuarioData.endereco.id ?? null,
                cep: usuarioData.endereco.cep || "",
                rua: usuarioData.endereco.rua || "",
                estado: usuarioData.endereco.estado || "",
                cidade: usuarioData.endereco.cidade || "",
                numero: numeroCarregado,
                bairro: usuarioData.endereco.bairro || "",
              }
            : null,
        });

        const legacyErrors = {};
        if (usuarioData?.cpf && !validarCPF(usuarioData.cpf)) {
          legacyErrors.cpf =
            "CPF inválido no cadastro atual. Informe um CPF válido para salvar.";
        }
        if (usuarioData?.telefone && !validarTelefone(usuarioData.telefone)) {
          legacyErrors.telefone =
            "Telefone inválido no cadastro atual. Informe um telefone válido para salvar.";
        }
        if (Object.keys(legacyErrors).length > 0) {
          setErrors((prev) => ({ ...prev, ...legacyErrors }));
        }
      } catch (error) {
        if (!active) return;
        setErrorMessage("Não foi possível carregar os dados do usuário.");
        setShowErrorAlert(true);
      } finally {
        if (active) setLoading(false);
      }
    };
    fetchData();
    return () => {
      active = false;
    };
  }, [authChecked, token, id]);

  const isSecretario = normalizedRoles.includes("secretario");

  useEffect(() => {
    if (!authChecked || !token || !isSecretario) return;

    let active = true;
    setProntuarioLoading(true);
    getConfiguracaoProntuario()
      .then((config) => {
        if (!active || !config) return;
        if (config.valorInicialConfigurado === true) {
          setProntuarioConfigurado(true);
          const valorExibido = config.valorInicial ?? config.ultimoValor;
          if (valorExibido !== null && valorExibido !== undefined) {
            setBaseProntuario(String(valorExibido));
          }
        }
      })
      .catch(() => {
        // Mantém formulário habilitado se não for possível consultar a configuração
      })
      .finally(() => {
        if (active) setProntuarioLoading(false);
      });

    return () => {
      active = false;
    };
  }, [authChecked, token, isSecretario]);

  if (!authChecked || loading) {
    return (
      <div className={styles.pageWrap}>
        <div className={styles.stateCard}>
          <div className={styles.stateIcon}>
            <FontAwesomeIcon icon={faSpinner} spin />
          </div>
          <h2 className={styles.stateTitle}>Carregando dados do perfil...</h2>
          <p className={styles.stateDesc}>Aguarde enquanto preparamos o formulário de edição.</p>
        </div>
      </div>
    );
  }

  if (!token) {
    return (
      <div className={styles.pageWrap}>
        <div className={styles.stateCard}>
          <div className={`${styles.stateIcon} ${styles.stateIconError}`}>
            <FontAwesomeIcon icon={faLock} />
          </div>
          <h2 className={styles.stateTitle}>Sessão não autenticada</h2>
          <p className={styles.stateDesc}>Faça login para editar seu perfil.</p>
        </div>
      </div>
    );
  }

  if (!hasPermission) {
    return (
      <div className={styles.pageWrap}>
        <div className={styles.stateCard}>
          <div className={`${styles.stateIcon} ${styles.stateIconError}`}>
            <FontAwesomeIcon icon={faLock} />
          </div>
          <h2 className={styles.stateTitle}>Acesso negado</h2>
          <p className={styles.stateDesc}>
            Você não tem permissão para acessar esta página.
          </p>
        </div>
      </div>
    );
  }

  const handleUsuarioChange = (event) => {
    const { name, value } = event.target;
    setUsuario((prev) => ({ ...prev, [name]: value }));
    setFormValidationNotice("");

    if (name === "cpf") {
      const cpfLimpo = value.replace(/[^\d]/g, "");
      if (cpfLimpo.length === 11 && !validarCPF(value)) {
        setErrors((prev) => ({ ...prev, cpf: "CPF inválido" }));
      } else {
        setErrors((prev) => ({ ...prev, cpf: "" }));
      }
    } else if (name === "telefone") {
      const telLimpo = value.replace(/\D/g, "");
      if (telLimpo.length >= 10 && !validarTelefone(value)) {
        setErrors((prev) => ({ ...prev, telefone: "Telefone inválido" }));
      } else {
        setErrors((prev) => ({ ...prev, telefone: "" }));
      }
    } else {
      setErrors((prev) => ({ ...prev, [name]: "" }));
    }
  };

  const handleAtivarEndereco = () => {
    setHasEndereco(true);
    setUsuario((prev) => ({
      ...prev,
      endereco: prev.endereco || { ...EMPTY_ENDERECO },
    }));
  };

  const handleEnderecoChange = (event) => {
    const { name, value } = event.target;
    setUsuario((prev) => ({
      ...prev,
      endereco: {
        ...(prev.endereco || EMPTY_ENDERECO),
        [name]: value,
      },
    }));
    setErrors((prev) => ({ ...prev, [name]: "" }));
    setFormValidationNotice("");
  };

  const fetchCepData = async (cep) => {
    const cepLimpo = String(cep || "").replace(/\D/g, "");
    if (cepLimpo.length !== 8) return;

    setShowErrorAlert(false);
    try {
      const response = await fetch(`https://viacep.com.br/ws/${cepLimpo}/json/`);
      const data = await response.json();
      if (!data.erro) {
        setUsuario((prev) => ({
          ...prev,
          endereco: {
            ...(prev.endereco || EMPTY_ENDERECO),
            estado: data.uf || prev.endereco?.estado || "",
            cidade: data.localidade || prev.endereco?.cidade || "",
            rua: data.logradouro || prev.endereco?.rua || "",
            bairro: data.bairro || prev.endereco?.bairro || "",
            cep,
          },
        }));
        setErrors((prev) => ({
          ...prev,
          cep: "",
          rua: "",
          bairro: "",
          cidade: "",
          estado: "",
        }));
      } else {
        setErrors((prev) => ({ ...prev, cep: "CEP não encontrado" }));
      }
    } catch {
      setErrors((prev) => ({ ...prev, cep: "Não foi possível consultar o CEP" }));
    }
  };

  const handleCepChange = (event) => {
    const { value } = event.target;
    setUsuario((prev) => ({
      ...prev,
      endereco: {
        ...(prev.endereco || EMPTY_ENDERECO),
        cep: value,
      },
    }));
    setErrors((prev) => ({ ...prev, cep: "" }));
    fetchCepData(value);
  };

  const handleBaseProntuarioChange = (event) => {
    const valor = event.target.value;
    setBaseProntuario(valor);

    if (!valor) {
      setErrors((prev) => ({ ...prev, baseProntuario: "" }));
      return;
    }

    const numero = Number(valor);
    if (!Number.isInteger(numero) || numero < 1) {
      setErrors((prev) => ({
        ...prev,
        baseProntuario: "Informe um número inteiro maior ou igual a 1",
      }));
    } else {
      setErrors((prev) => ({ ...prev, baseProntuario: "" }));
    }
  };

  const handleBaseProntuarioSave = async () => {
    if (savingProntuario || prontuarioConfigurado) return;
    const numero = Number(baseProntuario);
    if (!baseProntuario || !Number.isInteger(numero) || numero < 1) {
      setErrors((prev) => ({
        ...prev,
        baseProntuario: "Informe um número inteiro maior ou igual a 1",
      }));
      return;
    }

    setSavingProntuario(true);
    setShowProntuarioAlert(false);
    setShowProntuarioErrorAlert(false);
    setProntuarioErrorMessage("");

    try {
      const response = await definirValorInicialProntuario(numero);
      setProntuarioConfigurado(true);
      const valorSalvo = response?.valorInicial ?? response?.ultimoValor ?? numero;
      setBaseProntuario(String(valorSalvo));
      setShowProntuarioAlert(true);
      setErrors((prev) => ({ ...prev, baseProntuario: "" }));
    } catch (error) {
      const message =
        error?.response?.data?.message ||
        error?.response?.data?.error ||
        "Erro ao atualizar a base do prontuário.";
      setProntuarioErrorMessage(message);
      setShowProntuarioErrorAlert(true);
    } finally {
      setSavingProntuario(false);
    }
  };

  const parseNumeroEndereco = (valor) => {
    const trimmed = String(valor ?? "").trim();
    if (!trimmed) return null;
    if (/^s\/?n$/i.test(trimmed)) return 0;
    if (/^\d+$/.test(trimmed)) return parseInt(trimmed, 10);
    return Number.NaN;
  };

  const validateForm = () => {
    const newErrors = {};

    if (!String(usuario.nome || "").trim()) {
      newErrors.nome = "Campo obrigatório";
    }
    if (!String(usuario.email || "").trim()) {
      newErrors.email = "Campo obrigatório";
    }
    if (!usuario.cpf) {
      newErrors.cpf = "Campo obrigatório";
    } else if (!validarCPF(usuario.cpf)) {
      newErrors.cpf = "CPF inválido. Informe um CPF válido com 11 dígitos.";
    }
    if (!usuario.telefone) {
      newErrors.telefone = "Campo obrigatório";
    } else if (!validarTelefone(usuario.telefone)) {
      newErrors.telefone = "Telefone inválido. Informe DDD + número válido.";
    }

    if (hasEndereco && usuario.endereco) {
      if (!String(usuario.endereco.cep || "").trim()) newErrors.cep = "Campo obrigatório";
      if (!String(usuario.endereco.rua || "").trim()) newErrors.rua = "Campo obrigatório";
      if (!String(usuario.endereco.estado || "").trim()) newErrors.estado = "Campo obrigatório";
      if (!String(usuario.endereco.cidade || "").trim()) newErrors.cidade = "Campo obrigatório";
      const numeroParsed = parseNumeroEndereco(usuario.endereco.numero);
      if (numeroParsed === null) {
        newErrors.numero = "Campo obrigatório (informe um número, 0 ou S/N)";
      } else if (Number.isNaN(numeroParsed)) {
        newErrors.numero = "Número inválido (use dígitos, 0 ou S/N)";
      }
      if (!String(usuario.endereco.bairro || "").trim()) newErrors.bairro = "Campo obrigatório";
    }

    setErrors(newErrors);

    const errorKeys = Object.keys(newErrors);
    if (errorKeys.length > 0) {
      const labels = {
        nome: "Nome completo",
        email: "E-mail",
        cpf: "CPF",
        telefone: "Telefone",
        cep: "CEP",
        rua: "Rua",
        numero: "Número",
        bairro: "Bairro",
        cidade: "Cidade",
        estado: "Estado (UF)",
      };
      const camposComErro = errorKeys.map((k) => labels[k] || k).join(", ");
      setFormValidationNotice(
        `Corrija os campos destacados antes de salvar: ${camposComErro}.`
      );
      if (typeof document !== "undefined") {
        const firstId = `perfil-${errorKeys[0]}`;
        const el = document.getElementById(firstId);
        if (el) {
          el.scrollIntoView({ behavior: "smooth", block: "center" });
          el.focus?.();
        }
      }
      return false;
    }

    setFormValidationNotice("");
    return true;
  };

  const handleUsuarioUpdate = async (event) => {
    event?.preventDefault?.();
    if (isSubmitting) return;
    if (!validateForm()) return;

    const numeroNormalizado =
      hasEndereco && usuario.endereco
        ? parseNumeroEndereco(usuario.endereco.numero)
        : null;

    const usuarioToUpdate = {
      nome: usuario.nome.trim(),
      email: usuario.email.trim(),
      cpf: usuario.cpf,
      telefone: usuario.telefone,
      endereco:
        hasEndereco && usuario.endereco
          ? {
              id: usuario.endereco.id,
              cep: usuario.endereco.cep,
              rua: usuario.endereco.rua,
              estado: usuario.endereco.estado,
              cidade: usuario.endereco.cidade,
              numero: numeroNormalizado ?? 0,
              bairro: usuario.endereco.bairro,
            }
          : null,
    };

    setIsSubmitting(true);
    setShowErrorAlert(false);
    try {
      await updateUsuario(usuario.id, usuarioToUpdate);
      setShowAlert(true);
    } catch (error) {
      const isDataIntegrityError =
        error?.response?.data?.error === "Erro de integridade de dados" ||
        error?.response?.data?.message?.includes("violates foreign key constraint");
      if (error?.response?.data?.message && !isDataIntegrityError) {
        setErrorMessage(error.response.data.message);
      } else if (error?.response?.data?.error && !isDataIntegrityError) {
        setErrorMessage(error.response.data.error);
      } else {
        setErrorMessage("");
      }
      setShowErrorAlert(true);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={styles.pageWrap}>
      <div className={styles.topBar}>
        <button
          type="button"
          className={styles.backButton}
          onClick={() => router.push(perfilUrl)}
        >
          <FontAwesomeIcon icon={faArrowLeft} />
          <span>Voltar ao perfil</span>
        </button>
      </div>

      <div className={styles.pageHeader}>
        <span className={styles.pageIcon} aria-hidden="true">
          <FontAwesomeIcon icon={faPenToSquare} />
        </span>
        <div>
          <h1 className={styles.pageTitle}>Editar Meu Perfil</h1>
          <p className={styles.pageSubtitle}>
            Atualize seus dados cadastrais e informações de contato no sistema.
          </p>
        </div>
      </div>

      <form className={styles.formStack} onSubmit={handleUsuarioUpdate} noValidate>
        {formValidationNotice && (
          <div role="alert" className={styles.validationBanner}>
            {formValidationNotice}
          </div>
        )}
        <section className={styles.sectionCard}>
          <div className={styles.sectionHeader}>
            <div className={styles.sectionHeaderLeft}>
              <span className={styles.sectionIcon} aria-hidden="true">
                <FontAwesomeIcon icon={faUser} />
              </span>
              <h2 className={styles.sectionTitle}>Minhas Informações</h2>
            </div>
          </div>
          <div className={styles.sectionBody}>
            <div className={styles.formGrid}>
              <div className={`${styles.fieldGroup} ${styles.fieldFull}`}>
                <label htmlFor="perfil-nome" className={styles.label}>
                  Nome completo
                </label>
                <input
                  id="perfil-nome"
                  name="nome"
                  type="text"
                  className={`${styles.input} ${errors.nome ? styles.inputError : ""}`}
                  placeholder="Digite seu nome completo"
                  value={usuario.nome}
                  onChange={handleUsuarioChange}
                />
                {errors.nome && <span className={styles.errorText}>{errors.nome}</span>}
              </div>

              <div className={styles.fieldGroup}>
                <label htmlFor="perfil-cpf" className={styles.label}>
                  CPF
                </label>
                <InputMask
                  id="perfil-cpf"
                  mask="999.999.999-99"
                  name="cpf"
                  type="text"
                  className={`${styles.input} ${errors.cpf ? styles.inputError : ""}`}
                  placeholder="000.000.000-00"
                  value={usuario.cpf}
                  onChange={handleUsuarioChange}
                />
                {errors.cpf && <span className={styles.errorText}>{errors.cpf}</span>}
              </div>

              <div className={styles.fieldGroup}>
                <label htmlFor="perfil-telefone" className={styles.label}>
                  Telefone
                </label>
                <InputMask
                  id="perfil-telefone"
                  mask="(99) 99999-9999"
                  name="telefone"
                  type="tel"
                  className={`${styles.input} ${errors.telefone ? styles.inputError : ""}`}
                  placeholder="(87) 99999-9999"
                  value={usuario.telefone}
                  onChange={handleUsuarioChange}
                />
                {errors.telefone && (
                  <span className={styles.errorText}>{errors.telefone}</span>
                )}
              </div>
            </div>
          </div>
        </section>

        <section className={styles.sectionCard}>
          <div className={styles.sectionHeader}>
            <div className={styles.sectionHeaderLeft}>
              <span className={styles.sectionIcon} aria-hidden="true">
                <FontAwesomeIcon icon={faLocationDot} />
              </span>
              <h2 className={styles.sectionTitle}>Endereço</h2>
            </div>
            {!hasEndereco && (
              <button
                type="button"
                className={styles.subtleBtn}
                onClick={handleAtivarEndereco}
              >
                <FontAwesomeIcon icon={faPlus} />
                <span>Adicionar endereço</span>
              </button>
            )}
          </div>
          <div className={styles.sectionBody}>
            {hasEndereco && usuario.endereco ? (
              <div className={styles.formGrid}>
                <div className={styles.fieldGroup}>
                  <label htmlFor="perfil-cep" className={styles.label}>
                    CEP
                  </label>
                  <InputMask
                    id="perfil-cep"
                    mask="99999-999"
                    name="cep"
                    type="text"
                    className={`${styles.input} ${errors.cep ? styles.inputError : ""}`}
                    placeholder="00000-000"
                    value={usuario.endereco.cep}
                    onChange={handleCepChange}
                  />
                  {errors.cep && <span className={styles.errorText}>{errors.cep}</span>}
                </div>

                <div className={styles.fieldGroup}>
                  <label htmlFor="perfil-numero" className={styles.label}>
                    Número
                  </label>
                  <input
                    id="perfil-numero"
                    name="numero"
                    type="text"
                    className={`${styles.input} ${errors.numero ? styles.inputError : ""}`}
                    placeholder="Ex.: 120"
                    value={usuario.endereco.numero}
                    onChange={handleEnderecoChange}
                  />
                  {errors.numero && (
                    <span className={styles.errorText}>{errors.numero}</span>
                  )}
                </div>

                <div className={`${styles.fieldGroup} ${styles.fieldFull}`}>
                  <label htmlFor="perfil-rua" className={styles.label}>
                    Rua
                  </label>
                  <input
                    id="perfil-rua"
                    name="rua"
                    type="text"
                    className={`${styles.input} ${errors.rua ? styles.inputError : ""}`}
                    placeholder="Logradouro"
                    value={usuario.endereco.rua}
                    onChange={handleEnderecoChange}
                  />
                  {errors.rua && <span className={styles.errorText}>{errors.rua}</span>}
                </div>

                <div className={styles.fieldGroup}>
                  <label htmlFor="perfil-bairro" className={styles.label}>
                    Bairro
                  </label>
                  <input
                    id="perfil-bairro"
                    name="bairro"
                    type="text"
                    className={`${styles.input} ${errors.bairro ? styles.inputError : ""}`}
                    placeholder="Bairro"
                    value={usuario.endereco.bairro}
                    onChange={handleEnderecoChange}
                  />
                  {errors.bairro && (
                    <span className={styles.errorText}>{errors.bairro}</span>
                  )}
                </div>

                <div className={styles.fieldGroup}>
                  <label htmlFor="perfil-cidade" className={styles.label}>
                    Cidade
                  </label>
                  <input
                    id="perfil-cidade"
                    name="cidade"
                    type="text"
                    className={`${styles.input} ${errors.cidade ? styles.inputError : ""}`}
                    placeholder="Cidade"
                    value={usuario.endereco.cidade}
                    onChange={handleEnderecoChange}
                  />
                  {errors.cidade && (
                    <span className={styles.errorText}>{errors.cidade}</span>
                  )}
                </div>

                <div className={styles.fieldGroup}>
                  <label htmlFor="perfil-estado" className={styles.label}>
                    Estado (UF)
                  </label>
                  <input
                    id="perfil-estado"
                    name="estado"
                    type="text"
                    className={`${styles.input} ${errors.estado ? styles.inputError : ""}`}
                    placeholder="Ex.: PE"
                    value={usuario.endereco.estado}
                    onChange={handleEnderecoChange}
                  />
                  {errors.estado && (
                    <span className={styles.errorText}>{errors.estado}</span>
                  )}
                </div>
              </div>
            ) : (
              <p className={styles.helpText} style={{ marginBottom: 0 }}>
                Nenhum endereço vinculado a esta conta. Clique em{" "}
                <strong>Adicionar endereço</strong> caso deseje preenchê-lo.
              </p>
            )}
          </div>
        </section>

        {isSecretario && (
          <section className={styles.sectionCard}>
            <div className={styles.sectionHeader}>
              <div className={styles.sectionHeaderLeft}>
                <span className={styles.sectionIcon} aria-hidden="true">
                  <FontAwesomeIcon icon={faClipboardList} />
                </span>
                <h2 className={styles.sectionTitle}>Numeração do Prontuário</h2>
              </div>
              {prontuarioConfigurado && (
                <span className={styles.configuredBadge}>
                  <FontAwesomeIcon icon={faCheck} />
                  <span>Base já configurada</span>
                </span>
              )}
            </div>
            <div className={styles.sectionBody}>
              <p className={styles.helpText}>
                {prontuarioConfigurado
                  ? "A base inicial da numeração de prontuários já foi definida e não pode ser alterada novamente."
                  : "Defina o número inicial da contagem para novos prontuários gerados pelo HVU."}
              </p>
              <div className={styles.inlineActionRow}>
                <div className={`${styles.fieldGroup} ${styles.inlineFieldGrow}`}>
                  <label htmlFor="baseProntuario" className={styles.label}>
                    Base inicial do prontuário
                  </label>
                  <input
                    id="baseProntuario"
                    type="number"
                    min="1"
                    step="1"
                    className={`${styles.input} ${
                      errors.baseProntuario ? styles.inputError : ""
                    }`}
                    placeholder={prontuarioLoading ? "Carregando..." : "Ex.: 1000"}
                    value={baseProntuario}
                    onChange={handleBaseProntuarioChange}
                    disabled={prontuarioConfigurado || prontuarioLoading}
                  />
                  {errors.baseProntuario && (
                    <span className={styles.errorText}>{errors.baseProntuario}</span>
                  )}
                </div>

                {!prontuarioConfigurado && (
                  <button
                    type="button"
                    className={styles.primaryBtn}
                    onClick={handleBaseProntuarioSave}
                    disabled={savingProntuario || prontuarioLoading}
                  >
                    <FontAwesomeIcon icon={faCheck} />
                    <span>
                      {savingProntuario ? "Salvando..." : "Salvar base do prontuário"}
                    </span>
                  </button>
                )}
              </div>
            </div>
          </section>
        )}

        <div className={styles.footerActions}>
          <button
            type="button"
            className={styles.secondaryBtn}
            onClick={() => router.push(perfilUrl)}
            disabled={isSubmitting}
          >
            Cancelar
          </button>
          <button type="submit" className={styles.primaryBtn} disabled={isSubmitting}>
            <FontAwesomeIcon icon={faCheck} />
            <span>{isSubmitting ? "Salvando..." : "Salvar alterações"}</span>
          </button>
        </div>
      </form>

      <Alert
        message="Informações editadas com sucesso!"
        show={showAlert}
        url={perfilUrl}
      />
      {showErrorAlert && (
        <ErrorAlert
          message={errorMessage || "Erro ao editar informações, tente novamente."}
          show={showErrorAlert}
        />
      )}
      {showProntuarioAlert && (
        <Alert
          message="Base do prontuário atualizada com sucesso!"
          show={showProntuarioAlert}
          onClose={() => setShowProntuarioAlert(false)}
        />
      )}
      {showProntuarioErrorAlert && (
        <ErrorAlert message={prontuarioErrorMessage} show={showProntuarioErrorAlert} />
      )}
    </div>
  );
}

export default UpdateMeuPerfil;
