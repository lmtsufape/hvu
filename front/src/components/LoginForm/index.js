import "bootstrap/dist/css/bootstrap.min.css";
import styles from "./index.module.css";
import { useRouter } from "next/router";
import { postLogin } from "../../../common/postLogin";
import { useState } from "react";
//icone do olho importacao
import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEye, faEyeSlash } from "@fortawesome/free-solid-svg-icons";
import { getCurrentUsuario } from "../../../services/userService";
import { consultarEscopoContaSfar } from "../../sfar/medico/services/medicoSfarService";
import { toast } from "react-toastify";

function FormularioLogin() {
  const router = useRouter();

  const [errors, setErrors] = useState({
    login: "",
    senha: "",
  });
  const [isLoading, setIsLoading] = useState(false);

  const [login, setLogin] = useState("");
  const [senha, setSenha] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  // Função para formatar CPF corretamente enquanto o usuário digita
  const formatCPF = (value) => {
    value = value.replace(/\D/g, ""); // Remove tudo que não for número

    if (value.length > 3) {
      value = value.replace(/(\d{3})(\d)/, "$1.$2"); // Primeiro ponto
    }
    if (value.length > 6) {
      value = value.replace(/(\d{3})\.(\d{3})(\d)/, "$1.$2.$3"); // Segundo ponto
    }
    if (value.length > 9) {
      value = value.replace(/(\d{3})\.(\d{3})\.(\d{3})(\d)/, "$1.$2.$3-$4"); // Traço
    }

    return value;
  };

  // Função para detectar e formatar CPF, mas permitir e-mails normalmente
  const handleLoginChange = (e) => {
    let value = e.target.value;

    if (value.includes("@") || /[a-zA-Z]/.test(value)) {
      // Se for um e-mail, não aplica formatação
      setLogin(value);
    } else {
      // Se for apenas números, formata como CPF
      setLogin(formatCPF(value));
    }
  };

  const logged = async (e) => {
    e.preventDefault();
    if (validateForm()) {
      try {
        setIsLoading(true);
        const loginData = await postLogin(login, senha);
        let roles = Array.isArray(loginData?.roles) ? loginData.roles : [];
        try {
          const userData = await getCurrentUsuario();
          if (userData?.roles && Array.isArray(userData.roles) && userData.roles.length > 0) {
            roles = userData.roles;
          }
        } catch (err) {
          // Primeiro acesso de farmacêutico criado no Keycloak ainda sem registro complementar no banco
          if (!roles.includes("farmaceutico")) {
            throw err;
          }
        }
        if (roles.length > 0) {
          if (roles.includes("secretario")) {
            setIsLoading(false);
            router.push("/mainSecretario");
          } else if (roles.includes("medico")) {
            let somenteFarmacia = false;
            try {
              const escopo = await consultarEscopoContaSfar();
              somenteFarmacia = Boolean(escopo?.somenteFarmacia);
            } catch {
              somenteFarmacia = false;
            }
            try {
              window.localStorage.setItem(
                "sfar_somente_farmacia",
                String(somenteFarmacia)
              );
            } catch {
              // Ignora erro de storage
            }
            setIsLoading(false);
            router.push(somenteFarmacia ? "/sfar/medico" : "/mainMedico");
          } else if (roles.includes("tutor")) {
            setIsLoading(false);
            router.push("/mainTutor");
          } else if (roles.includes("patologista")) {
            setIsLoading(false);
            router.push("/lapa/telaprincipallaudos");
          } else if (roles.includes("admin_lapa")) {
            setIsLoading(false);
            router.push("/lapa/homeAdmin");
          } else if (roles.includes("farmaceutico")) {
            setIsLoading(false);
            router.push("/sfar/farmaceutico");
          } else {
            setIsLoading(false);
          }
        } else {
          setIsLoading(false);
        }
      } catch (error) {
        if (error?.response?.status === 401) {
          toast.error("Email e/ou senha inválidos!");
        } else {
          toast.error(
            "Ocorreu um erro ao tentar fazer login. Tente novamente mais tarde."
          );
        }
        setIsLoading(false);
      }
    }
  };

  //Funcao para validar o formulario de login
  const validateForm = () => {
    const newErrors = {};

    if (!login) {
      newErrors.login = "Email é obrigatório";
    }
    if (!senha) {
      newErrors.senha = "Senha é obrigatória";
    }

    setErrors(newErrors);

    return Object.keys(newErrors).length === 0;
  };



  //função para alternar a visibilidade da senha
  const togglePasswordVisibility = () => {
    setShowPassword(!showPassword);
  };

  //retono do componente
  return (
    <>
      <div className={styles.form}>
        <div className="form-group">
          <label htmlFor="loginInput">
          CPF ou E-mail<span className={styles.obrigatorio}>*</span>
          </label>
          <input
            type="text"
            className={`form-control ${styles.input} ${
              errors.login ? "is-invalid" : ""
            }`}
            id="loginInput"
            aria-describedby="emailHelp"
            placeholder="Digite seu CPF ou email"
            name="email"
            value={login}
            onChange={handleLoginChange}
            required
          />
          {errors.login && (
            <div className={`invalid-feedback ${styles.error_message}`}>
              {errors.login}
            </div>
          )}
        </div>
        <div className="form-group">
          <label htmlFor="exampleInputPassword1">
            Senha<span className={styles.obrigatorio}>*</span>
          </label>
          <div className="input-group">
            <input
              type={showPassword ? "text" : "password"}
              className={`form-control ${styles.input} ${
                errors.senha ? "is-invalid" : ""
              }`}
              id="exampleInputPassword1"
              placeholder="Digite sua senha"
              name="senha"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              required
            />
            <span
              className={`input-group-text ${styles.eyeIcon}`}
              onClick={togglePasswordVisibility}
            >
              {<FontAwesomeIcon icon={showPassword ? faEyeSlash : faEye} />}
            </span>
            {errors.senha && (
              <div className={`invalid-feedback ${styles.error_message}`}>
                {errors.senha}
              </div>
            )}
          </div>
        </div>

        <div className={styles.input}>
          {errors.login && (
            <div className={`invalid-feedback ${styles.error_message}`}>
              {errors.login}
            </div>
          )}
        </div>

        <button
          className="btn btn-link"
          type="button"
          onClick={() => router.push("/forgotPassword")}
        >
          Esqueceu a senha?{" "}
        </button>
      </div>
      <div className={styles.button_box}>
        <button
          onClick={logged}
          type="submit"
          className="btn btn-primary"
          id={styles.entrar_button}
          disabled={isLoading}
        >
          {isLoading ? (
            <div className="spinner-border spinner-border-sm" role="status">
              <span className="visually-hidden">Loading...</span>
            </div>
          ) : (
            "Entrar"
          )}
        </button>
        <div className={styles.criar_button_box}>
          <h6>Não possui conta? </h6>
          <button
            type="button"
            onClick={() => router.push("/createTutor")}
            className="btn btn-link"
          >
            Crie agora
          </button>
        </div>
      </div>
    </>
  );
}

export default FormularioLogin;
