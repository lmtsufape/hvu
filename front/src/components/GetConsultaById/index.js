import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import styles from "./index.module.css";
import { getConsultaById } from '../../../services/consultaService';
import { getFichasByAnimalId } from '../../../services/fichaService';
import VoltarButton from '../VoltarButton';
import { EditarWhiteButton } from '../WhiteButton';


// Função para formatar o conteúdo da ficha (COPIADA DO SEU OUTRO ARQUIVO)
const formatFichaContent = (content) => {
    if (!content || typeof content !== 'object') {
        return <p>Sem conteúdo disponível</p>;
    }
    // Se o conteúdo for uma string JSON, precisa ser parseado primeiro.
    const parsedContent = typeof content === 'string' ? JSON.parse(content) : content;

    return Object.entries(parsedContent).map(([key, value]) => {
        const formattedKey = key.replace(/([A-Z])/g, ' $1').replace(/^./, (str) => str.toUpperCase());
        if (typeof value === 'object' && value !== null) {
            return (
                <div key={key}>
                    <strong>{formattedKey}:</strong>
                    <div style={{ marginLeft: '20px' }}>{formatFichaContent(value)}</div>
                </div>
            );
        }
        return (
            <p key={key}>
                <strong>{formattedKey}:</strong> {String(value)}
            </p>
        );
    });
};

function GetConsultaById() {
    const router = useRouter();
    const { id } = router.query;
    const [consulta, setConsulta] = useState({});
    const [roles, setRoles] = useState([]);
    const [token, setToken] = useState("");
    const [loading, setLoading] = useState(true);

    const [showFichas, setShowFichas] = useState(true);
    const [selectedFichaId, setSelectedFichaId] = useState(null);
    const [fichasAnimal, setFichasAnimal] = useState([]);
    const [loadingFichas, setLoadingFichas] = useState(false);
    const [novaFichaSelecionada, setNovaFichaSelecionada] = useState("");

    useEffect(() => {
        if (typeof window !== 'undefined') {
            const storedToken = localStorage.getItem('token');
            const storedRoles = JSON.parse(localStorage.getItem('roles'));
            setToken(storedToken || "");
            setRoles(storedRoles || []);
        }
    }, []);

    useEffect(() => {
        if (id) {
            const fetchData = async () => {
                try {
                    const consultaData = await getConsultaById(id);
                    setConsulta(consultaData || {});
                    const animalId = consultaData?.animal?.id;
                    if (animalId) {
                        setLoadingFichas(true);
                        try {
                            const fichasRes = await getFichasByAnimalId(animalId);
                            setFichasAnimal(Array.isArray(fichasRes) ? fichasRes : []);
                        } catch (fichaErr) {
                            console.error('Erro ao buscar fichas do animal:', fichaErr);
                            setFichasAnimal([]);
                        } finally {
                            setLoadingFichas(false);
                        }
                    } else {
                        setFichasAnimal([]);
                    }
                } catch (error) {
                    console.error('Erro ao buscar consulta:', error);
                } finally {
                    setLoading(false); // Marcar como carregado após buscar os dados
                }
            };
            fetchData();
        }
    }, [id]);

    // Verifica se os dados estão carregando
    if (loading) {
        return <div className={styles.message}>Carregando dados do usuário...</div>;
    }

    // Verifica se o usuário tem permissão
    if (!roles.includes("medico") && !roles.includes("patologista")) {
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

    const formatDateTime = (dateString) => {
        if (!dateString) return 'Data não informada';
        const date = new Date(dateString);
        if (Number.isNaN(date.getTime())) return 'Data não informada';
        return `${String(date.getDate()).padStart(2, '0')}/${String(
            date.getMonth() + 1
        ).padStart(2, '0')}/${date.getFullYear()} às ${String(
            date.getHours()
        ).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
    };

    const toggleFichaDisplay = (fichaId) => {
        setSelectedFichaId((prevId) => (prevId === fichaId ? null : fichaId));
    };


    // Mapeamento de nomes de ficha para rotas
const rotasPorNome = {
    "Ficha clínica ortopédica": "/updateFichaOrtopedica",
    "Ficha clínica cardiológica": "/updateFichaCardiologica",
    "Ficha Clínica Médica": "/updateFichaClinicaMedica",
    "Ficha clínico médica de retorno": "/updateFichaMedicaRetorno",
    "Ficha dermatológica de retorno": "/updateFichaDermatologicaRetorno",
    "Ficha de solicitação de citologia": "/updateFichaSolicitacaoCitologia",
    "Ficha clínica dermatológica": "/updateFichaDermatologica",
    "Ficha de Retorno Clínico de Animais Silvestres e Exóticos": "/updateFichaRetornoClinicoSil",
    "Ficha clínica neurológica": "/updateFichaNeurologica",
    "Ficha de sessão": "/updateFichaSessao",
    "Ficha de Reabilitação Integrativa": "/updateFichaReabilitacao",
    "Ficha Solicitação de Exame": "/updateFichaSolicitacaoExame",
    "Ficha Clínica Médica (silvestres ou exóticos)": "/updateFichaClinicaMedicaSilvestres",
    "Ficha Anestesiológica": "/updateFichaAnestesiologia",
    "Ficha de ato cirúrgico": "/updateFichaAtoCirurgico"
};

const handleVisualizar = (ficha) => {
    const basePath = rotasPorNome[ficha.nome];
    if (basePath) {
        const consultaId = id;
        const animalId = consulta?.animal?.id;
        // Redireciona para a página de edição, adicionando o ID da ficha e o modo de visualização
        const urlCorreta = `${basePath}?fichaId=${ficha.id}&animalId=${animalId}&consultaId=${consultaId}&modo=visualizar`;
        router.push(urlCorreta);
    } else {
        console.error(`Rota de visualização não encontrada para a ficha: ${ficha.nome}`);
        alert(`Visualização para "${ficha.nome}" não implementada.`);
    }
};

const handleAdicionarNovaFicha = () => {
    const animalId = consulta?.animal?.id;
    if (!animalId || !novaFichaSelecionada) return;
    const basePath = rotasPorNome[novaFichaSelecionada];
    if (!basePath) return;
    router.push(`${basePath}?animalId=${animalId}&modo=criar`);
};

    const fichasDados = fichasAnimal;

    return (
        <div className={styles.container}>
            < VoltarButton />
            <h1>Informações da consulta</h1>
            <ul>
                {consulta && ( 
                    <li key={consulta.id} className={styles.infos_box}>
                        <div className={styles.identificacao}>
                            <div className={styles.nome_animal}>{consulta.animal && consulta.animal.nome}</div>
                            <div className={styles.especie_animal}>Paciente</div>
                        </div>
                        <div className={styles.form}>
                            <div className={styles.box}>
                                <div className={styles.lista}>
                                    <div className={styles.infos}>
                                        <h6>Peso atual</h6>
                                        <p>{consulta.pesoAtual}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Queixa principal</h6>
                                        <p>{consulta.queixaPrincipal}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Suspeitas clínicas</h6>
                                        <p>{consulta.suspeitasClinicas}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Veterinário&#40;a&#41;</h6>
                                        <p>{consulta.medico && consulta.medico.nome}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Próxima consulta</h6>
                                        <p>{consulta.proximaConsulta === true ? "Retorno" : "Atendimento clínico"}</p>
                                    </div>
                                </div>

                                <div className={styles.lista}>
                                    <div className={styles.infos}>
                                        <h6>Idade Atual</h6>
                                        <p>{consulta.idadeAtual}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Alterações clínicas diversas</h6>
                                        <p>{consulta.alteracoesClinicasDiversas}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Alimentação</h6>
                                        <p>{consulta.alimentacao}</p>
                                    </div>
                                    <div className={styles.infos}>
                                        <h6>Encaminhamento</h6>
                                        <p>{consulta.encaminhamento?.nome || "Não possui encaminhamento"}</p>
                                    </div>
                                </div>
                            </div>

                            
                            <div className={styles.box_ficha_toggle}>
                                <button
                                    type="button"
                                    className={`${styles.toggleButton} ${showFichas ? styles.minimize : styles.expand}`}
                                    onClick={() => setShowFichas((prev) => !prev)}
                                    style={{ marginBottom: '0.7rem' }}
                                >
                                    {showFichas ? "Ocultar Fichas do Paciente" : `Fichas do Paciente (${fichasDados.length})`}
                                </button>
                                {showFichas && (
                                    <div className={styles.ficha_container}>
                                        {roles.includes("medico") && consulta?.animal?.id && (
                                            <div className={styles.addFichaRow}>
                                                <select
                                                    className={styles.addFichaSelect}
                                                    value={novaFichaSelecionada}
                                                    onChange={(e) => setNovaFichaSelecionada(e.target.value)}
                                                >
                                                    <option value="">Selecionar tipo de ficha...</option>
                                                    {Object.keys(rotasPorNome).map((tipo) => (
                                                        <option key={tipo} value={tipo}>
                                                            {tipo}
                                                        </option>
                                                    ))}
                                                </select>
                                                <button
                                                    type="button"
                                                    className={styles.addFichaButton}
                                                    disabled={!novaFichaSelecionada}
                                                    onClick={handleAdicionarNovaFicha}
                                                >
                                                    Adicionar nova ficha
                                                </button>
                                            </div>
                                        )}
                                        <div className={styles.form_box}>
                                            <div className={styles.box_ficha_buttons}>
                                                {loadingFichas ? (
                                                    <p className={styles.no_fichas}>Carregando fichas do paciente...</p>
                                                ) : fichasDados.length > 0 ? (
                                                    fichasDados.map((ficha) => (
                                                        <div key={ficha.id} className={styles.ficha_item}>
                                                            <button
                                                                type="button"
                                                                className={styles.ficha_button}
                                                                onClick={() => handleVisualizar(ficha)}
                                                            >
                                                                <span className={styles.fichaCardMain}>
                                                                    <strong>{ficha.nome || "Ficha sem nome"}</strong>
                                                                    <span className={styles.fichaCardMeta}>
                                                                        Médico: {ficha.medico?.nome || "Não informado"} · {formatDateTime(ficha.dataHora)}
                                                                    </span>
                                                                </span>
                                                                <span className={styles.fichaCardAction}>Visualizar</span>
                                                            </button>
                                                        </div>
                                                    ))
                                                ) : (
                                                    <p className={styles.no_fichas}>Nenhuma ficha registrada para este paciente.</p>
                                                )}
                                            </div>
                                        </div>
                                    </div>
                                )}
                            </div>

                            <div className={styles.botao}>
                               { roles.includes("medico") && ( <EditarWhiteButton page={"updateConsulta"} id={consulta.id}/> )}
                            </div>
                        </div>
                    </li>
                )}
            </ul>
        </div>
    );
}

export default GetConsultaById;
