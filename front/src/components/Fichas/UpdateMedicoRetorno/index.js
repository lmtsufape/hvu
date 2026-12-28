import React, { useState, useEffect } from "react";
import "bootstrap/dist/css/bootstrap.min.css";
import { useRouter } from "next/router";
import dynamic from 'next/dynamic';
import moment from "moment";

import styles from "./index.module.css";
import Alert from "../../Alert";
import ErrorAlert from "../../ErrorAlert";
import ClinicaMedicaRetornoStep1 from "./AnamneseRetorno";
import ClinicaMedicaRetornoStep2 from "./ExameFisicoSistemaRetorno";
import ClinicaMedicaRetornoPDF from './ClinicaMedicaRetornoPDF';

import { getCurrentUsuario } from "../../../../services/userService";
import { getFichaById, updateFicha, createFicha } from "../../../../services/fichaService";
import { getAnimalById } from "../../../../services/animalService";
import { getTutorByAnimal } from "../../../../services/tutorService";
import { getMedicoById } from "../../../../services/medicoService";

// Dynamic import fora do componente
const PDFLink = dynamic(
  () => import('@react-pdf/renderer').then((mod) => mod.PDFDownloadLink), 
  { ssr: false }
);

const DownloadPdfStyledButton = ({ ficha, animal, tutor, medicoLogado }) => (
  <button type="button" className={styles.green_buttonFichas} style={{ width: 'auto', padding: '0 1.5rem' }}>
    <PDFLink 
      document={<ClinicaMedicaRetornoPDF ficha={ficha} animal={animal} tutor={tutor} medicoLogado={medicoLogado} />} 
      fileName={`FichaClinicaRetorno_${animal?.nome ? animal.nome.replace(/\s/g, '_') : 'animal'}.pdf`} 
      style={{ color: 'inherit', textDecoration: 'none' }}
    >
      {({ loading }) => (loading ? 'Gerando...' : 'Baixar PDF')}
    </PDFLink>
  </button>
);

function FichaMedicaRetorno({ animalId: animalIdProp, fichaId: fichaIdProp, modo: modoProp }) {
  const modo = modoProp;
  const router = useRouter();
  const queryAnimalId = animalIdProp;
  const queryFichaId = fichaIdProp;
  const queryConsultaId = undefined;

  const [step, setStep] = useState(1);
  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState("");
  const [loading, setLoading] = useState(true);
  const [showErrorAlert, setShowErrorAlert] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [showAlert, setShowAlert] = useState(false);

  const [consultaId, setConsultaId] = useState(null);
  const [fichaId, setFichaId] = useState(null);
  const [animalId, setAnimalId] = useState(null);
  const [data, setData] = useState("");
  const [isReadOnly, setIsReadOnly] = useState(false);

  const [animal, setAnimal] = useState({});
  const [tutor, setTutor] = useState({});
  const [medicoLogado, setMedicoLogado] = useState(null);

  const nextStep = () => setStep((s) => s + 1);
  const prevStep = () => setStep((s) => s - 1);

  const [formData, setFormData] = useState({
    // página 1
    peso: "",
    anamneseHistoricoClinico: "",
    opc: {
      antiRabica: false,
      giardia: false,
      leishmaniose: false,
      tosseDosCanis: false,
      polivalenteCanina: false,
      polivalenteFelina: false,
      outros: false,
      naoVacinado: false,
      naoInformado: false,
    },
    vacinacao: {
      antiRabica: "",
      giardia: "",
      leishmaniose: "",
      tosseDosCanis: "",
      polivalenteCanina: "",
      polivalenteFelina: "",
      outros: "",
      naoVacinado: "",
      naoInformado: "",
    },
    vermifugacaoDetalhes: {
      vermifugacao: '',
      produto: '',
      data: '',
    },
    ectoparasitosDetalhes: {
      ectoparasitos: '',
      produto: '',
      data: '',
    },
    tpc: "",
    turgorCutaneo: "",
    freqCardiaca: "",
    freqRespiratoria: "",
    ExameFisico: {
      alimentacao: "",
      postura: "",
      nivelConsciencia: "",
      temperatura: "",
      score: "",
      freqCardiaca: "",
      freqRespiratoria: "",
      hidratacao: "",
      tpc: "",
      turgor: "",
      mucosas: "",
      linfonodosGeral: "",
      linfonodosLocal: []
    },
    option: {
      roseas: false,
      roseasPalidas: false,
      porcelanicas: false,
      hiperemicas: false,
      cianoticas: false,
      ictaricas: false,
      naoAvaliado: false
    },
    mucosas: {
      roseas: "",
      roseasPalidas: "",
      porcelanicas: "",
      hiperemicas: "",
      cianoticas: "",
      ictaricas: "",
      naoAvaliado: ""
    },
    linfonodos: {},
    // página 2
    fisicogeral: {},
    diagnostico: {},
    plantonistas: "",
    medicosResponsaveis: "",
  });

  useEffect(() => {
    if (modo === 'visualizar') {
      setIsReadOnly(true);
    }
  }, [modo]);

  useEffect(() => {
    if (router.isReady) {
      if (queryConsultaId) setConsultaId(queryConsultaId);
      if (queryFichaId) setFichaId(queryFichaId);
      if (queryAnimalId) setAnimalId(queryAnimalId);
    }
  }, [router.isReady, queryConsultaId, queryFichaId, queryAnimalId]);

  useEffect(() => {
    if (typeof window !== "undefined") {
      setToken(localStorage.getItem("token") ?? "");
      setRoles(JSON.parse(localStorage.getItem("roles") ?? "[]"));
    }
  }, []);

  useEffect(() => {
    if (!router.isReady) return;

    const targetAnimalId = animalId || queryAnimalId;
    const targetFichaId = fichaId || queryFichaId;

    let active = true;
    setLoading(true);

    const fetchAll = async () => {
      try {
        const tasks = [];

        if (targetAnimalId) {
          tasks.push(
            Promise.all([
              getAnimalById(targetAnimalId),
              getTutorByAnimal(targetAnimalId),
            ]).then(([animalData, tutorData]) => {
              if (!active) return;
              setAnimal(animalData || {});
              setTutor(tutorData || {});
            })
          );
        }

        if (modo === "criar") {
          tasks.push(
            getCurrentUsuario().then(async (userData) => {
              if (!active) return;
              if (userData?.usuario?.id) {
                const medicoData = await getMedicoById(userData.usuario.id);
                if (active) setMedicoLogado(medicoData || null);
              }
            })
          );
        } else if (targetFichaId) {
          tasks.push(
            getFichaById(targetFichaId).then((formDataResponse) => {
              if (!active) return;
              if (formDataResponse?.conteudo) {
                setFormData(
                  typeof formDataResponse.conteudo === 'string'
                    ? JSON.parse(formDataResponse.conteudo)
                    : formDataResponse.conteudo
                );
              }
              setData(formDataResponse?.dataHora || "");
              setMedicoLogado(formDataResponse?.medico || null);
            })
          );
        }

        await Promise.all(tasks);
      } catch (error) {
        console.error('Erro ao carregar dados da ficha de retorno:', error);
      } finally {
        if (active) setLoading(false);
      }
    };

    fetchAll();
    return () => {
      active = false;
    };
  }, [router.isReady, animalId, queryAnimalId, fichaId, queryFichaId, modo]);

  if (loading) return <p>Carregando…</p>;
  if (!token) return <p>Acesso negado – faça login.</p>;
  if (!roles.includes("medico") && !roles.includes("patologista")) return <p>Acesso negado – sem permissão.</p>;

  const handleCheckboxChange = (event, field) => {
    const { value, checked } = event.target;
    setFormData((prev) => ({
      ...prev,
      [field]: checked
        ? [...(prev[field] || []), value]
        : (prev[field] || []).filter((item) => item !== value),
    }));
  };

  const handleCheckboxChangeVacinacao = (e) => {
    const { name, checked } = e.target;
    setFormData((prevState) => ({
      ...prevState,
      opc: {
        ...prevState.opc,
        [name]: checked
      }
    }));
  };

  const handleLocationChange = (e) => {
    const { name, value } = e.target;
    setFormData((prevState) => ({
      ...prevState,
      vacinacao: {
        ...prevState.vacinacao,
        [name]: value
      }
    }));
  };

  const handleChangeAtualizaSelect = (e) => {
    const { name, value } = e.target;
    setFormData((prevData) => ({
      ...prevData,
      [name]: value,
    }));
  };

  const handleCheckboxChangeMucosas = (e) => {
    const { name, checked } = e.target;
    setFormData((prevState) => ({
      ...prevState,
      option: {
        ...prevState.option,
        [name]: checked
      }
    }));
  };

  const handleLinfonodoChange = (e, linfonodo) => {
    const { checked } = e.target;
    setFormData((prevState) => {
      const updatedLinfonodos = { ...prevState.linfonodos };
      if (checked) {
        updatedLinfonodos[linfonodo] = [];
      } else {
        delete updatedLinfonodos[linfonodo];
      }
      return {
        ...prevState,
        linfonodos: updatedLinfonodos
      };
    });
  };

  const handleCaracteristicaChange = (e, linfonodo) => {
    const { name, checked } = e.target;
    setFormData((prevState) => {
      const currentValues = prevState.linfonodos?.[linfonodo] || [];
      let nextValues = checked
        ? [...currentValues, name]
        : currentValues.filter((item) => item !== name);

      if (name === "reativos" && checked) {
        nextValues = nextValues.filter((item) => item !== "semAlteracao");
      }
      if (name === "semAlteracao" && checked) {
        nextValues = nextValues.filter((item) => item !== "reativos");
      }

      return {
        ...prevState,
        linfonodos: {
          ...prevState.linfonodos,
          [linfonodo]: nextValues
        }
      };
    });
  };

  const handleChangeSelect = (e) => {
    setFormData((prev) => ({
      ...prev,
      tipo: {
        ...prev.tipo,
        [e.target.name]: e.target.value
      }
    }));
  };

  const handleMucosaLocationChange = (e) => {
    const { name, value } = e.target;
    setFormData((prevState) => ({
      ...prevState,
      mucosas: {
        ...prevState.mucosas,
        [name]: value,
      },
    }));
  };

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target;
    const finalValue = type === 'checkbox' ? checked : value;

    if (name.includes('.')) {
      const path = name.split('.');
      setFormData((prev) => {
        const clone = structuredClone(prev);
        let ref = clone;
        for (let i = 0; i < path.length - 1; i++) {
          if (!ref[path[i]]) ref[path[i]] = {};
          ref = ref[path[i]];
        }
        ref[path[path.length - 1]] = finalValue;
        return clone;
      });
    } else {
      setFormData((prev) => ({
        ...prev,
        [name]: finalValue
      }));
    }
  };

  const handleSubmit = async (event) => {
    if (event?.preventDefault) event.preventDefault();
    setShowErrorAlert(false);

    const currentModo = modo;
    const currentFichaId = fichaId || queryFichaId;

    const dataFormatada = moment(data).isValid() 
      ? moment(data).format("YYYY-MM-DDTHH:mm:ss") 
      : moment().format("YYYY-MM-DDTHH:mm:ss");

    const fichaData = {
      nome: "Ficha clínico médica de retorno",
      conteudo: {
        ...formData
      },
      dataHora: dataFormatada,
      animalId: Number(animalId)
    };

    try {
      if (currentModo === "criar" || !currentFichaId || currentFichaId === "null") {
        await createFicha(fichaData);
      } else {
        await updateFicha(fichaData, currentFichaId);
      }
      setShowAlert(true);
    } catch (error) {
      console.error("Erro ao salvar ficha:", error);
      setErrorMessage(error?.response?.data?.message || (currentModo === "criar" || !currentFichaId ? "Erro ao criar ficha" : "Erro ao editar ficha"));
      setShowErrorAlert(true);
    }
  };

  const renderStep = () => {
    switch (step) {
      case 1:
        return (
          <ClinicaMedicaRetornoStep1
            formData={formData}
            handleChange={handleChange}
            handleCheckboxChange={handleCheckboxChange}
            nextStep={nextStep}
            handleCheckboxChangeVacinacao={handleCheckboxChangeVacinacao}
            handleLocationChange={handleLocationChange}
            handleChangeAtualizaSelect={handleChangeAtualizaSelect}
            handleCheckboxChangeMucosas={handleCheckboxChangeMucosas}
            handleLinfonodoChange={handleLinfonodoChange}
            handleCaracteristicaChange={handleCaracteristicaChange}
            handleChangeSelect={handleChangeSelect}
            handleMucosaLocationChange={handleMucosaLocationChange}
          />
        );
      case 2:
        return (
          <ClinicaMedicaRetornoStep2
            formData={formData}
            setFormData={setFormData}
            handleChange={handleChange}
            handleCheckboxChange={handleCheckboxChange}
            prevStep={prevStep}
            handleSubmit={handleSubmit}
            medicoLogado={medicoLogado}
          />
        );
      default:
        return null;
    }
  };

  return (
    <div className={styles.container}>
      {renderStep()}

      <div className={styles.footerControls}>
        {!loading && animal?.id && tutor?.id && medicoLogado && (
          <DownloadPdfStyledButton ficha={formData} animal={animal} tutor={tutor} medicoLogado={medicoLogado} />
        )}
      </div>

      <div className={styles.pagination}>
        {[1, 2].map((p) => (
          <button
            key={p}
            className={styles.pageButton}
            onClick={() => setStep(p)}
            disabled={p === step}
          >
            {p}
          </button>
        ))}
      </div>

      {showAlert && (
        <div className={styles.alert}>
          <Alert
            message={modo === "criar" ? "Ficha criada com sucesso!" : "Ficha editada com sucesso!"}
            show={showAlert}
            url={consultaId ? `/createConsulta/${consultaId}` : (animalId ? `/getAllConsultas/${animalId}` : `/getAllConsultas`)}
          />
        </div>
      )}
      {showErrorAlert && (
        <div className={styles.alert}>
          <ErrorAlert
            message={errorMessage || (modo === "criar" ? "Erro ao criar ficha" : "Erro ao editar ficha")}
            show={showErrorAlert}
          />
        </div>
      )}
    </div>
  );
}

export default FichaMedicaRetorno;