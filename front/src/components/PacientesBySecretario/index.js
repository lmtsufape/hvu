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

    const filteredPacientes = pacientes.filter(item => {
        const term = searchTerm.trim().toLowerCase();
        if (!term) return true;
        return (
            (item.animalNome || "").toLowerCase().includes(term) ||
            (item.racaNome || "").toLowerCase().includes(term) ||
            (item.especieNome || "").toLowerCase().includes(term)
        );
    });

    return (
        <div className={styles.container}>
            <VoltarButton />
            <h1>Listagem de pacientes</h1>
            <div className={styles.navbar}>
                <SearchBar
                    className={styles.pesquisa}
                    placeholder={"Buscar paciente, raça ou espécie"}
                    onSearchChange={handleSearchChange}
                />
            </div>
            {filteredPacientes.length === 0 ? (
                <p className={styles.paragrafo}>Nenhum paciente encontrado com o termo buscado.</p>
            ) : (
                <ul className={styles.lista}>
                    {filteredPacientes.map(item => (
                        <li key={item.animalId} className={styles.info_box} style={{ flexDirection: "row", alignItems: "center" }}>
                            <div className={styles.info}>
                                <h6>Paciente</h6>
                                <p>{item.animalNome || "Não informado"}</p>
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
