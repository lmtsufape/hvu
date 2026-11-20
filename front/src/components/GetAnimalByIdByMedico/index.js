import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import styles from "./index.module.css";
import { getAnimalById } from '../../../services/animalService';
import HistoricoFichasAnimal from '../HistoricoFichasAnimal';
import VoltarButton from '../VoltarButton';
import { EditarWhiteButton, ConsultasWhiteButton } from '../WhiteButton';

function GetAnimalByIdByMedico() {
    const router = useRouter();
    const { id } = router.query;
    const [animal, setAnimal] = useState({});
    const [roles, setRoles] = useState([]);
    const [token, setToken] = useState("");
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        if (typeof window !== 'undefined') {
            const storedToken = localStorage.getItem('token');
            const storedRoles = JSON.parse(localStorage.getItem('roles'));
            setToken(storedToken || "");
            setRoles(storedRoles || []);
        }
    }, []);

    useEffect(() => {
        if (!router.isReady) return;
        if (!id) {
            setLoading(false);
            return;
        }

        const fetchData = async () => {
            try {
                const animalData = await getAnimalById(id);
                setAnimal(animalData || {});
            } catch (error) {
                console.error('Erro ao buscar animal:', error);
            } finally {
                setLoading(false); // Marcar como carregado após buscar os dados
            }
        };
        fetchData();
    }, [router.isReady, id]);

    // Verifica se os dados estão carregando
    if (loading) {
        return <div className={styles.message}>Carregando dados do usuário...</div>;
    }

    // Verifica se o usuário tem permissão
    const rolesNormalizadas = roles.map((role) =>
        String(role || '').replace(/^ROLE_/i, '').toLowerCase()
    );
    if (!rolesNormalizadas.includes("medico") && !rolesNormalizadas.includes("patologista")) {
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

    const formatDate = (dateString) => {
        if (!dateString) return 'Não definida';
        const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(String(dateString));
        if (match) {
            return `${match[3]}/${match[2]}/${match[1]}`;
        }
        const options = { day: '2-digit', month: '2-digit', year: 'numeric' };
        return new Date(dateString).toLocaleDateString('pt-BR', options);
    };

    return (
        <div className={styles.container}>
            < VoltarButton />
            <h1>Informações do animal</h1>
            <ul>
                {animal && ( 
                    <li key={animal.id} className={styles.contentWrapper}>
                        <div className={styles.infos_box}>
                        <div className={styles.identificacao}>
                            <div className={styles.nome_animal}>{animal.nome}</div>
                            <div className={styles.especie_animal}>Nome</div>
                        </div>
                        <div className={styles.form}>
                            <div className={styles.box}>
                                <div className={styles.lista}>
                                    <div className={styles.infos}>
                                        <h6>Espécie</h6>
                                        <p>{animal.raca && animal.raca.especie && animal.raca.especie.nome}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Sexo</h6>
                                        <p>{animal.sexo}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Peso</h6>
                                        <p>{animal.peso === 0 || animal.peso === '' ? 'Não definido' : animal.peso}</p>
                                    </div>
                                </div>

                                <div className={styles.lista}>
                                    <div className={styles.infos}>
                                        <h6>Raça</h6>
                                        <p>{animal.raca && animal.raca.nome}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Porte</h6>
                                        <p>{animal.raca && animal.raca.porte ? animal.raca && animal.raca.porte : 'Não definido'}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Data de nascimento</h6>
                                        <p>{animal.dataNascimento ? formatDate(animal.dataNascimento) : 'Não definida'}</p>
                                    </div>
                                </div>

                                <div className={styles.lista}>
                                    <div className={styles.infos}>
                                        <h6>Alergias</h6>
                                        <p>{animal.alergias ? animal.alergias : 'Não definidas'}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Número de prontuário</h6>
                                        <p>{animal.codigoProntuario ? animal.codigoProntuario : 'Não definido'}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Origem do animal</h6>
                                        <p>{animal.origemAnimal ? animal.origemAnimal : 'Não definido'}</p>
                                    </div>
                                </div>
                            </div>
                            <div className={styles.botao}>
                                {/*{animal.origemAnimal === "HVU" && (<ConsultasWhiteButton page={"getAllConsultas"} id={animal.id}/>)}*/}
                                <EditarWhiteButton page={"updateAnimalBySecretarioAndMedico"} id={animal.id}/>
                            </div>
                        </div>
                    </div>

                    <div className={styles.historicoSection}>
                        <h2>Histórico de fichas clínicas</h2>
                        <HistoricoFichasAnimal
                            animalId={id}
                            embedded
                            skipPermissionCheck
                        />
                    </div>
                    </li>
                )}
            </ul>
        </div>
    );
}

export default GetAnimalByIdByMedico;
