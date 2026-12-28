import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import styles from "./index.module.css";
import SearchBar from '../SearchBar';
import { getPacientes } from '../../../services/animalService';
import VoltarButton from '../VoltarButton';

function PacientesBySecretario() {
    const [pacientes, setPacientes] = useState([]);
    const [searchTerm, setSearchTerm] = useState('');
    const [roles, setRoles] = useState([]);
    const [token, setToken] = useState("");
    const [loading, setLoading] = useState(true);

    const router = useRouter();

    useEffect(() => {
        if (typeof window !== 'undefined') {
            const storedToken = localStorage.getItem('token');
            const storedRoles = JSON.parse(localStorage.getItem('roles'));
            setToken(storedToken || "");
            setRoles(storedRoles || []);
        }
    }, []);

    useEffect(() => {
        const fetchData = async () => {
            try {
                const data = await getPacientes({ origem: "HVU" });
                setPacientes(data || []);
            } catch (error) {
                console.error('Erro ao buscar pacientes:', error);
            } finally {
                setLoading(false);
            }
        };
        fetchData();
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

    const handleSearchChange = (term) => {
        setSearchTerm(term);
    };

    const normalizarTexto = (texto) =>
        (texto || "")
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .toLowerCase();

    const filteredPacientes = pacientes.filter(item => {
        const term = normalizarTexto(searchTerm.trim());
        if (!term) return true;
        return (
            normalizarTexto(item.animalNome).includes(term) ||
            normalizarTexto(item.racaNome).includes(term) ||
            normalizarTexto(item.especieNome).includes(term) ||
            normalizarTexto(item.codigoProntuario).includes(term) ||
            normalizarTexto(item.tutorNome).includes(term)
        );
    });

    return (
        <div className={styles.container}>
            <VoltarButton />
            <h1>Listagem de pacientes</h1>
            <div className={styles.navbar}>
                <SearchBar
                    className={styles.pesquisa}
                    placeholder={"Buscar por paciente, prontuário, tutor, raça ou espécie"}
                    onSearchChange={handleSearchChange}
                />
            </div>
            {filteredPacientes.length === 0 ? (
                <p className={styles.paragrafo}>Nenhum paciente encontrado com o termo buscado.</p>
            ) : (
                <ul className={styles.lista}>
                    {filteredPacientes.map(item => (
                        <li key={item.animalId} className={styles.info_box}>
                            <div className={styles.info}>
                                <h6>Paciente</h6>
                                <p>{item.animalNome || "Não informado"}</p>
                            </div>
                            <div className={styles.info}>
                                <h6>Prontuário</h6>
                                <p>{item.codigoProntuario || "Sem prontuário"}</p>
                            </div>
                            <div className={styles.info}>
                                <h6>Tutor</h6>
                                <p>{item.tutorNome || "Não informado"}</p>
                            </div>
                            <div className={styles.info}>
                                <h6>Espécie</h6>
                                <p>{item.especieNome || "Não especificado"}</p>
                            </div>
                            <div className={styles.info}>
                                <h6>Raça</h6>
                                <p>{item.racaNome || "Não especificado"}</p>
                            </div>
                            <div className={styles.button_box}>
                                <button
                                    className={styles.acessar_button}
                                    onClick={() => router.push(`/getTutorByIdSecretario/0/${item.animalId}`)}
                                >
                                    Visualizar
                                </button>
                            </div>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
}

export default PacientesBySecretario;
