import React, { useState, useEffect } from "react";
import { useRouter } from "next/router";
import InputMask from "react-input-mask";
import styles from "./index.module.css";
import VoltarButton from "../VoltarButton";
import { CancelarWhiteButton } from "../WhiteButton";
import { createMedico } from "../../../services/medicoService";
import EspecialidadeList from "@/hooks/useEspecialidadeList";
import axios from "axios";
import Alert from "../Alert";
import ErrorAlert from "../ErrorAlert";

import { FontAwesomeIcon } from "@fortawesome/react-fontawesome";
import { faEye, faEyeSlash } from "@fortawesome/free-solid-svg-icons";

function formatCpf(value) {
    const digits = String(value || "").replace(/\D/g, "").slice(0, 11);
    if (digits.length <= 3) return digits;
    if (digits.length <= 6) return `${digits.slice(0, 3)}.${digits.slice(3)}`;
    if (digits.length <= 9) {
        return `${digits.slice(0, 3)}.${digits.slice(3, 6)}.${digits.slice(6)}`;
    }
    return `${digits.slice(0, 3)}.${digits.slice(3, 6)}.${digits.slice(6, 9)}-${digits.slice(9)}`;
}

function formatTelefone(value) {
    const digits = String(value || "").replace(/\D/g, "").slice(0, 11);
    if (digits.length === 0) return "";
    if (digits.length <= 2) return `(${digits}`;
    if (digits.length <= 6) return `(${digits.slice(0, 2)}) ${digits.slice(2)}`;
    if (digits.length <= 10) {
        return `(${digits.slice(0, 2)}) ${digits.slice(2, 6)}-${digits.slice(6)}`;
    }
    return `(${digits.slice(0, 2)}) ${digits.slice(2, 7)}-${digits.slice(7)}`;
}

function CreateMedico() {
    const router = useRouter();

    const [showAlert, setShowAlert] = useState(false);
    const [showErrorAlert, setShowErrorAlert] = useState(false);
    const [errorMessage, setErrorMessage] = useState("");

    const { especialidades } = EspecialidadeList();
    const [selectEspecialidade, setSelectEspecialidade] = useState(null);
    const [errors, setErrors] = useState({});
    const [cityStateLoading, setCityStateLoading] = useState(false);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [selectedEspecialidades, setSelectedEspecialidades] = useState([]);

    const [medico, setMedico] = useState({
        nome: "",
        email: "",
        senha: "",
        cpf: "",
        telefone: "",
        crmv: "",
        confirmarSenha: "",
        endereco: {
            cep: "",
            rua: "",
            estado: "",
            cidade: "",
            numero: "",
            bairro: ""
        },
        especialidade: []
    });


    const [showPassword, setShowPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);

    const [roles, setRoles] = useState([]);
    const [token, setToken] = useState("");

    useEffect(() => {
        if (typeof window !== 'undefined') {
            const storedToken = localStorage.getItem('token');
            const storedRoles = JSON.parse(localStorage.getItem('roles'));
            setToken(storedToken || "");
            setRoles(storedRoles || []);
        }
    }, []);

    // Verifica se o usuário tem permissão
    if (!roles.includes("secretario")) {
        return (
            <div className={styles.container}>
                <h3 className={styles.message}>Acesso negado: Você não tem permissão para acessar esta página.</h3>
            </div>
        );
    }

    if (!token) {
        return (
            <div className={styles.container}>
                <h3 className={styles.message}>Acesso negado: Faça login para acessar esta página.</h3>
            </div>
        );
    }

    const handleEspecialidadeSelection = (event) => {
        const especialidadeId = parseInt(event.target.value);
        if (!selectedEspecialidades.find(espec => espec.id === especialidadeId)) {
            const especialidadeSelected = especialidades.find(espec => espec.id === especialidadeId);
            setSelectedEspecialidades([...selectedEspecialidades, especialidadeSelected]);
        } else {
            setSelectedEspecialidades(selectedEspecialidades.filter(espec => espec.id !== especialidadeId));
        }
    };

    const handleMedicoChange = (event) => {
        const { name, value } = event.target;
        let nextValue = value;
        if (name === "cpf") {
            nextValue = formatCpf(value);
        } else if (name === "telefone") {
            nextValue = formatTelefone(value);
        }
        setMedico((prev) => ({ ...prev, [name]: nextValue }));
        if (errors[name]) {
            setErrors((prev) => {
                const next = { ...prev };
                delete next[name];
                return next;
            });
        }
    };

    const handleEnderecoChange = (event) => {
        const { name, value } = event.target;
        setMedico((prev) => ({
            ...prev,
            endereco: {
                ...prev.endereco,
                [name]: value
            }
        }));
        if (errors[name]) {
            setErrors((prev) => {
                const next = { ...prev };
                delete next[name];
                return next;
            });
        }
    };

    const handleCreateMedico = async (event) => {
        event.preventDefault();
        if (isSubmitting) return;

        const validationErrors = validateFields(medico);
        if (Object.keys(validationErrors).length > 0) {
            setErrors(validationErrors);
            return;
        }

        const MedicoToCreate = {
            nome: medico.nome,
            email: medico.email,
            senha: medico.senha,
            cpf: medico.cpf,
            telefone: medico.telefone,
            crmv: medico.crmv,
            endereco: {
                cep: medico.endereco.cep,
                rua: medico.endereco.rua,
                estado: medico.endereco.estado,
                cidade: medico.endereco.cidade,
                numero: medico.endereco.numero,
                bairro: medico.endereco.bairro
            },
            especialidade: selectedEspecialidades.map(espec => ({ id: espec.id }))
        };

        setIsSubmitting(true);
        setShowErrorAlert(false);
        try {
            await createMedico(MedicoToCreate);
            localStorage.setItem("token", token);
            setShowAlert(true);
        } catch (error) {
            console.error("Erro ao criar médico:", error);

            const isDataIntegrityError = error?.response?.data?.error === "Erro de integridade de dados" || error?.response?.data?.message?.includes("violates foreign key constraint");
            const isRawValidationDump = error?.response?.data?.message?.includes("ConstraintViolation");
            if (error?.response?.data?.message && !isDataIntegrityError && !isRawValidationDump) {
                setErrorMessage(error?.response?.data?.message);
            } else if (error?.response?.data?.error && !isDataIntegrityError && !isRawValidationDump) {
                setErrorMessage(error?.response?.data?.error);
            } else {
                setErrorMessage("");
            }
            setShowErrorAlert(true);
        } finally {
            setIsSubmitting(false);
        }
    };

    const isValidCPF = (cpf) => {
        cpf = cpf.replace(/[^\d]+/g, '');
        if (cpf.length !== 11) return false;

        // Elimina CPFs inválidos conhecidos
        if (/^(\d)\1+$/.test(cpf)) return false;

        // Valida 1o digito
        let add = 0;
        for (let i = 0; i < 9; i++) {
            add += parseInt(cpf.charAt(i)) * (10 - i);
        }
        let rev = 11 - (add % 11);
        if (rev === 10 || rev === 11) rev = 0;
        if (rev !== parseInt(cpf.charAt(9))) return false;

        // Valida 2o digito
        add = 0;
        for (let i = 0; i < 10; i++) {
            add += parseInt(cpf.charAt(i)) * (11 - i);
        }
        rev = 11 - (add % 11);
        if (rev === 10 || rev === 11) rev = 0;
        if (rev !== parseInt(cpf.charAt(10))) return false;

        return true;
    };

    const validateFields = (medico) => {
        const errors = {};
        if (!medico.nome) {
            errors.nome = "Campo obrigatório";
        }
        if (!medico.email) {
            errors.email = "Campo obrigatório";
        }
        if (!/\S+@\S+\.\S+/.test(medico.email)) {
            errors.email = "E-mail inválido";
        }
        if (!medico.senha) {
            errors.senha = "Campo obrigatório";
        } else if (medico.senha.length < 8) {
            errors.senha = "A senha deve ter pelo menos 8 caracteres.";
        }
        if (!medico.cpf) {
            errors.cpf = "Campo obrigatório";
        } else if (!isValidCPF(medico.cpf)) {
            errors.cpf = "CPF inválido";
        }
        if (!medico.telefone) {
            errors.telefone = "Campo obrigatório";
        }
        if (!medico.crmv) {
            errors.crmv = "Campo obrigatório";
        }
        if (!medico.confirmarSenha) {
            errors.confirmarSenha = "Campo obrigatório";
        } else if (medico.confirmarSenha !== medico.senha) {
            errors.confirmarSenha = "As senhas não coincidem.";
        }
        if (selectedEspecialidades.length === 0) {
            errors.especialidade = "Selecione pelo menos uma especialidade.";
        }
        if (!medico.endereco.cep) {
            errors.cep = "Campo obrigatório";
        } else if (medico.endereco.cep.replace(/\D/g, '').length !== 8) {
            errors.cep = "CEP inválido";
        } else if (errors.cep === "CEP não encontrado") {
            errors.cep = "CEP não encontrado";
        }
        if (!medico.endereco.rua) {
            errors.rua = "Campo obrigatório";
        }
        if (!medico.endereco.estado) {
            errors.estado = "Campo obrigatório";
        }
        if (!medico.endereco.cidade) {
            errors.cidade = "Campo obrigatório";
        }
        if (!medico.endereco.numero) {
            errors.numero = "Campo obrigatório";
        }
        if (!medico.endereco.bairro) {
            errors.bairro = "Campo obrigatório";
        }

        return errors;
    };

    const handleCEPChange = async (event) => {
        let cep = event.target.value;
        cep = cep.replace(/\D/g, ""); // Remove todos os caracteres não numéricos
        setMedico({
            ...medico,
            endereco: {
                ...medico.endereco,
                cep: cep
            }
        });
        if (/^\d{8}$/.test(cep)) { // Verifica se a string do CEP tem exatamente 8 dígitos
            try {
                setCityStateLoading(true);
                const response = await axios.get(`https://viacep.com.br/ws/${cep}/json/`);
                if (response.data.erro) {
                    setErrors(prev => ({ ...prev, cep: "CEP não encontrado" }));
                    setCityStateLoading(false);
                    return;
                }
                setErrors(prev => { const e = { ...prev }; delete e.cep; return e; });
                const { localidade, uf, logradouro, bairro } = response.data;
                setMedico({
                    ...medico,
                    endereco: {
                        ...medico.endereco,
                        cep: cep,
                        cidade: localidade,
                        estado: uf,
                        rua: logradouro,
                        bairro: bairro
                    }
                });
                setCityStateLoading(false);
            } catch (error) {
                console.error("Erro ao buscar CEP:", error);
                setErrors(prev => ({ ...prev, cep: "CEP não encontrado" }));
                setCityStateLoading(false);
            }
        } else {
            setErrors(prev => { const e = { ...prev }; delete e.cep; return e; });
        }
    };

    const togglePasswordVisibility = () => {
        setShowPassword(!showPassword);
    };

    const toggleConfirmPasswordVisibility = () => {
        setShowConfirmPassword(!showConfirmPassword);
    };

    return (
        <div className={styles.container}>
            <VoltarButton />
            <h1>Cadastro do(a) médico(a) veterinário(a)</h1>

            <form className={styles.inputs_container} onSubmit={handleCreateMedico}>

                <div className={styles.boxcadastro}>
                    <div className={styles.cadastrotutor}>
                        <div className={styles.titulo}>Profissional</div>
                        {renderMedicoInput("Nome Completo", "Digite o nome completo", "nome", medico.nome, handleMedicoChange, "text", errors.nome)}
                        <div className="row">
                            <div className={`col ${styles.col}`}>
                                {renderMedicoInput("E-mail", "Digite o email", "email", medico.email, handleMedicoChange, "email", errors.email)}
                                {renderMedicoInput("CPF", "000.000.000-00", "cpf", medico.cpf, handleMedicoChange, "text", errors.cpf, null, false, null, { inputMode: "numeric", maxLength: 14 })}
                                {renderMedicoInput("Crie uma senha", "Digite uma senha", "senha", medico.senha, handleMedicoChange, "password", errors.senha, null, showPassword, togglePasswordVisibility)}
                                {renderMedicoInput("Confirmar senha", "Confirme a senha", "confirmarSenha", medico.confirmarSenha, handleMedicoChange, "password", errors.confirmarSenha, null, showConfirmPassword, toggleConfirmPasswordVisibility)}
                            </div>
                            <div className={`col ${styles.col}`}>
                                {renderMedicoInput("Telefone", "(00) 00000-0000", "telefone", medico.telefone, handleMedicoChange, "tel", errors.telefone, null, false, null, { inputMode: "numeric", maxLength: 15 })}
                                {renderMedicoInput("CRMV", "Conselho Federal de Medicina Veterinária", "crmv", medico.crmv, handleMedicoChange, "text", errors.crmv)}

                                <div className="mb-3">
                                    <label htmlFor="especialidade" className="form-label">Especialidade <span className={styles.obrigatorio}>*</span></label>
                                    <select
                                        className={`form-select ${styles.input} ${errors.especialidade ? "is-invalid" : ""}`}
                                        name="especialidade"
                                        aria-label="Selecione uma especialidade"
                                        value={selectEspecialidade || ""}
                                        onChange={handleEspecialidadeSelection}
                                    >
                                        <option value="">Selecione a especialidade</option>
                                        {especialidades.map((especialidade) => (
                                            <option key={especialidade.id} value={especialidade.id}>
                                                {especialidade.nome}
                                            </option>
                                        ))}
                                    </select>
                                    {errors.especialidade && <div className={`invalid-feedback ${styles.error_message}`}>{errors.especialidade}</div>}
                                </div>
                                <div>
                                    {selectedEspecialidades.map(especialidade => (
                                        <div key={especialidade.id}>
                                            <input
                                                type="checkbox"
                                                className={`form-check-input ${styles.checkbox}`}
                                                checked
                                                onChange={() => handleEspecialidadeSelection({ target: { value: especialidade.id } })}
                                            />
                                            <label className={styles.input}>{especialidade.nome}</label>
                                        </div>
                                    ))}
                                </div>
                            </div>
                        </div>
                    </div>
                </div>

                {medico.endereco && (
                    <div className={styles.boxcadastro}>
                        <div className={styles.titulo}>Endereço</div>
                        <div className="mb-3">
                            <div className="row">
                                <div className={`col ${styles.col}`}>
                                    {renderEnderecoInput("CEP", "cep", medico.endereco.cep, handleCEPChange, "Digite o CEP", "text", errors.cep, "99999-999")}
                                    {renderEnderecoInput("Rua", "rua", medico.endereco.rua, handleEnderecoChange, "", "text", errors.rua)}
                                    {renderEnderecoInput("Cidade", "cidade", medico.endereco.cidade, handleEnderecoChange, "", "text", errors.cidade)}
                                </div>
                                <div className={`col ${styles.col}`}>
                                    {renderEnderecoInput("Número", "numero", medico.endereco.numero, handleEnderecoChange, "Digite o número do endereço", "text", errors.numero)}
                                    {renderEnderecoInput("Bairro", "bairro", medico.endereco.bairro, handleEnderecoChange, "", "text", errors.bairro)}
                                    {renderEnderecoInput("Estado", "estado", medico.endereco.estado, handleEnderecoChange, "", "text", errors.estado)}
                                </div>
                            </div>
                        </div>
                    </div>
                )}

                <div className={styles.button_box}>
                    <CancelarWhiteButton />
                    <button type="submit" className={styles.criar_button} disabled={isSubmitting || cityStateLoading}>
                        {isSubmitting || cityStateLoading ? "Aguarde..." : "Cadastrar"}
                    </button>
                </div>

            </form>
            {<Alert message="Veterinário(a) cadastrado(a) com sucesso!" show={showAlert} url={`/getAllMedicos`} />}
            {showErrorAlert && <ErrorAlert message={errorMessage || "Erro ao cadastrar veterinário(a), tente novamente."} show={showErrorAlert} />}
        </div>
    );
}

function renderMedicoInput(label, placeholder, name, value, onChange, type = "text", errorMessage = null, mask = null, showPassword = false, togglePasswordVisibility = null, extraProps = {}) {
    const InputComponent = mask ? InputMask : 'input';
    const maskProps = mask ? { mask } : {};

    return (
        <div className="mb-3">
            <label htmlFor={name} className="form-label">{label} <span className={styles.obrigatorio}>*</span></label>
            <div className="input-group">
                <InputComponent
                    {...maskProps}
                    {...extraProps}
                    type={showPassword ? 'text' : type}
                    className={`form-control ${styles.input} ${errorMessage ? "is-invalid" : ""}`}
                    name={name}
                    placeholder={placeholder}
                    value={value}
                    onChange={onChange}
                />
                {type === 'password' && (
                    <span className="input-group-text" onClick={togglePasswordVisibility} style={{ cursor: "pointer" }}>
                        <FontAwesomeIcon icon={showPassword ? faEyeSlash : faEye} />
                    </span>
                )}
            </div>
            {errorMessage && <div className={`invalid-feedback ${styles.error_message}`}>{errorMessage}</div>}
        </div>
    );
}

function renderEnderecoInput(label, name, value, onChange, placeholder, type = "text", errorMessage = null, mask) {
    const InputComponent = mask ? InputMask : 'input';
    const inputProps = mask ? { mask } : {};

    return (
        <div className="mb-3">
            <label htmlFor={name} className="form-label">{label} <span className={styles.obrigatorio}>*</span></label>
            <InputComponent
                type={type}
                className={`form-control ${styles.input} ${errorMessage ? "is-invalid" : ""}`}
                name={name}
                placeholder={placeholder}
                value={value}
                onChange={onChange}
                {...inputProps}
            />
            {errorMessage && <div className={`invalid-feedback ${styles.error_message}`}>{errorMessage}</div>}
        </div>
    );
}

export default CreateMedico;
