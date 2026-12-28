import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/router";
import styles from "./index.module.css";
import { getFichasByAnimalId } from "../../../services/fichaService";
import { getAnimalById } from "../../../services/animalService";

const normalizarTexto = (texto) =>
  (texto || "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();

const normalizarRole = (role) =>
  String(role || "")
    .replace(/^ROLE_/i, "")
    .toLowerCase();

function HistoricoFichasAnimal({
  animalId: animalIdProp,
  embedded = false,
  skipPermissionCheck = false,
  allowedRoles = ["medico"],
}) {
  const router = useRouter();
  const [fichas, setFichas] = useState([]);
  const [animalInfo, setAnimalInfo] = useState(null);
  const [searchTerm, setSearchTerm] = useState("");
  const [filtroTipoFicha, setFiltroTipoFicha] = useState("");
  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState("");
  const [loading, setLoading] = useState(true);
  const [erro, setErro] = useState("");
  const [fichaGeralSelecionada, setFichaGeralSelecionada] = useState("");

  const rotasPorNome = {
    "Ficha clínica ortopédica": "/updateFichaOrtopedica",
    "Ficha clínica cardiológica": "/updateFichaCardiologica",
    "Ficha Clínica Médica": "/updateFichaClinicaMedica",
    "Ficha clínico médica de retorno": "/updateFichaMedicaRetorno",
    "Ficha dermatológica de retorno": "/updateFichaDermatologicaRetorno",
    "Ficha de solicitação de citologia": "/updateFichaSolicitacaoCitologia",
    "Ficha clínica dermatológica": "/updateFichaDermatologica",
    "Ficha de Retorno Clínico de Animais Silvestres e Exóticos":
      "/updateFichaRetornoClinicoSil",
    "Ficha clínica neurológica": "/updateFichaNeurologica",
    "Ficha de sessão": "/updateFichaSessao",
    "Ficha de Reabilitação Integrativa": "/updateFichaReabilitacao",
    "Ficha Solicitação de Exame": "/updateFichaSolicitacaoExame",
    "Ficha Clínica Médica (silvestres ou exóticos)":
      "/updateFichaClinicaMedicaSilvestres",
    "Ficha Anestesiológica": "/updateFichaAnestesiologia",
    "Ficha de ato cirúrgico": "/updateFichaAtoCirurgico",
  };

  useEffect(() => {
    if (!animalIdProp) {
      if (router.isReady) {
        setFichas([]);
        setErro("");
        setLoading(false);
      }
      return;
    }

    let ativo = true;
    setLoading(true);
    setErro("");

    const animalPromise = !embedded
      ? getAnimalById(animalIdProp).catch(() => null)
      : Promise.resolve(null);

    Promise.all([getFichasByAnimalId(animalIdProp), animalPromise])
      .then(([resultado, animalRes]) => {
        if (!ativo) return;
        setFichas(Array.isArray(resultado) ? resultado : []);
        if (!embedded) {
          setAnimalInfo(animalRes || null);
        }
      })
      .catch((error) => {
        if (!ativo) return;
        console.error("Erro ao carregar fichas:", error);
        setFichas([]);
        if (error?.response?.status === 403) {
          setErro("Você não tem permissão para visualizar as fichas deste animal.");
        } else if (error?.response?.status === 404) {
          setErro("Animal não encontrado.");
        } else {
          setErro("Erro ao carregar o histórico de fichas do paciente.");
        }
      })
      .finally(() => {
        if (ativo) {
          setLoading(false);
        }
      });

    return () => {
      ativo = false;
    };
  }, [animalIdProp, router.isReady, embedded]);

  useEffect(() => {
    if (typeof window !== "undefined") {
      setToken(localStorage.getItem("token") || "");
      try {
        const storedRoles = JSON.parse(localStorage.getItem("roles") || "[]");
        setRoles(Array.isArray(storedRoles) ? storedRoles : []);
      } catch {
        setRoles([]);
      }
    }
  }, []);

  const rolesNormalizadas = useMemo(
    () => roles.map(normalizarRole),
    [roles],
  );

  const isMedico = rolesNormalizadas.includes("medico");

  const tiposFichaDisponiveis = useMemo(
    () => [...new Set(fichas.map((ficha) => ficha.nome).filter(Boolean))].sort(),
    [fichas],
  );

  const fichasFiltradas = useMemo(() => {
    const termo = normalizarTexto(searchTerm.trim());
    return fichas.filter((ficha) => {
      const correspondeBusca =
        !termo ||
        normalizarTexto(ficha.medico?.nome).includes(termo) ||
        normalizarTexto(ficha.nome).includes(termo);
      const correspondeTipo =
        !filtroTipoFicha || ficha.nome === filtroTipoFicha;
      return correspondeBusca && correspondeTipo;
    });
  }, [fichas, searchTerm, filtroTipoFicha]);

  const formatDate = (dateString) => {
    if (!dateString) return "Data não informada";
    const date = new Date(dateString);
    if (Number.isNaN(date.getTime())) return "Data inválida";
    return `${String(date.getDate()).padStart(2, "0")}/${String(
      date.getMonth() + 1,
    ).padStart(2, "0")}/${date.getFullYear()} às ${String(
      date.getHours(),
    ).padStart(2, "0")}:${String(date.getMinutes()).padStart(2, "0")}`;
  };

  const navegarParaFicha = (nome, fichaId, modo) => {
    const path = rotasPorNome[nome];
    if (!path) {
      alert(`A rota para "${nome}" ainda não foi implementada.`);
      return;
    }

    const params = new URLSearchParams();
    if (modo !== "criar" && fichaId) {
      params.set("fichaId", String(fichaId));
    }
    if (animalIdProp) {
      params.set("animalId", String(animalIdProp));
    }
    params.set("modo", modo);

    router.push(`${path}?${params.toString()}`);
  };

  const temFiltrosAtivos = Boolean(searchTerm.trim() || filtroTipoFicha);

  const limparFiltros = () => {
    setSearchTerm("");
    setFiltroTipoFicha("");
  };

  if (loading) {
    return <div className={styles.message}>Carregando histórico do paciente...</div>;
  }

  const allowedNormalizadas = allowedRoles.map(normalizarRole);
  if (
    !skipPermissionCheck &&
    (!token || !allowedNormalizadas.some((role) => rolesNormalizadas.includes(role)))
  ) {
    return (
      <div className={styles.container}>
        <h3 className={styles.message}>Acesso negado.</h3>
      </div>
    );
  }

  return (
    <div
      className={`${styles.pageContainer} ${
        embedded ? styles.embeddedContainer : ""
      }`}
    >
      <div className={styles.headerArea}>
        {!embedded && (
          <>
            <div className={styles.titleMeusAgendamentos}>
              <h1>Histórico de Fichas do Paciente</h1>
            </div>
            {animalInfo && (
              <div className={styles.pacienteResumo}>
                <div className={styles.pacienteResumoItem}>
                  <span className={styles.pacienteResumoLabel}>Paciente</span>
                  <span className={styles.pacienteResumoValor}>
                    {animalInfo.nome || "Não informado"}
                  </span>
                </div>
                <div className={styles.pacienteResumoItem}>
                  <span className={styles.pacienteResumoLabel}>Número de prontuário</span>
                  <span className={styles.pacienteResumoValor}>
                    {animalInfo.codigoProntuario || "Não definido"}
                  </span>
                </div>
              </div>
            )}
          </>
        )}

        {isMedico && (
          <div className={styles.filtrosContainer}>
            <div className={styles.filtroRow}>
              <div className={styles.filtroGroup}>
                <select
                  className={styles.filtroSelect}
                  value={fichaGeralSelecionada}
                  onChange={(event) => setFichaGeralSelecionada(event.target.value)}
                >
                  <option value="">Selecionar ficha para adicionar...</option>
                  {Object.keys(rotasPorNome).map((tipo) => (
                    <option key={tipo} value={tipo}>
                      {tipo}
                    </option>
                  ))}
                </select>
              </div>
              <button
                type="button"
                className={styles.acessar_button}
                disabled={!fichaGeralSelecionada || !animalIdProp}
                onClick={() =>
                  fichaGeralSelecionada &&
                  navegarParaFicha(fichaGeralSelecionada, null, "criar")
                }
              >
                Adicionar Ficha
              </button>
            </div>
          </div>
        )}

        <div className={styles.filtrosContainer}>
          <div className={styles.filtroRow}>
            <div className={styles.filtroGroup}>
              <input
                className={styles.filtroInput}
                placeholder="Buscar por nome do médico ou tipo de ficha"
                value={searchTerm}
                onChange={(event) => setSearchTerm(event.target.value)}
              />
            </div>
            <div className={styles.filtroGroup}>
              <select
                className={styles.filtroSelect}
                value={filtroTipoFicha}
                onChange={(event) => setFiltroTipoFicha(event.target.value)}
              >
                <option value="">Todos os tipos</option>
                {tiposFichaDisponiveis.map((tipo) => (
                  <option key={tipo} value={tipo}>
                    {tipo}
                  </option>
                ))}
              </select>
            </div>
            {temFiltrosAtivos && (
              <button
                type="button"
                className={styles.limparFiltrosButton}
                onClick={limparFiltros}
              >
                Limpar filtros
              </button>
            )}
          </div>
        </div>
      </div>

      {erro ? (
        <div className={styles.message}>{erro}</div>
      ) : fichasFiltradas.length === 0 ? (
        <div className={styles.message}>
          {temFiltrosAtivos
            ? "Nenhuma ficha encontrada com os filtros informados."
            : "Não há fichas registradas para este animal."}
        </div>
      ) : (
        <ul className={styles.list}>
          {fichasFiltradas.map((ficha) => (
            <li key={ficha.id} className={styles.ficha_item}>
              <div className={styles.ficha_info}>
                <span className={styles.ficha_nome}>
                  {ficha.nome || "Ficha sem nome"}
                </span>
                <span className={styles.ficha_medico}>
                  Médico: {ficha.medico?.nome || "Não informado"}
                </span>
                <span className={styles.ficha_data}>
                  Criada em: {formatDate(ficha.dataHora)}
                </span>
              </div>
              <div style={{ display: "flex", gap: "8px" }}>
                <button
                  type="button"
                  className={styles.acessar_button}
                  onClick={() => navegarParaFicha(ficha.nome, ficha.id, "visualizar")}
                >
                  Visualizar
                </button>
                {isMedico && (
                  <button
                    type="button"
                    className={styles.acessar_button}
                    onClick={() => navegarParaFicha(ficha.nome, ficha.id, "editar")}
                  >
                    Editar
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

export default HistoricoFichasAnimal;
