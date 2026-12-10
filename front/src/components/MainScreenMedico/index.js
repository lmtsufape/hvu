import React, { useState, useEffect } from "react";
import { useRouter } from "next/router";
import styles from "./index.module.css";
import { getCurrentUsuario } from "../../../services/userService";
import SfarIcon from "../../sfar/shared/components/SfarIcon";

function MainScreenMedico() {
  const router = useRouter();

  const [userId, setUserId] = useState(null);
  const [userName, setUserName] = useState("");
  const [roles, setRoles] = useState([]);
  const [token, setToken] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const storedToken = localStorage.getItem("token");
      const storedRoles = JSON.parse(localStorage.getItem("roles") || "[]");
      setToken(storedToken || "");
      setRoles(Array.isArray(storedRoles) ? storedRoles : []);
    }
  }, []);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const userData = await getCurrentUsuario();
        setUserId(userData?.usuario?.id ?? null);
        setUserName(userData?.usuario?.nome || "");
      } catch (error) {
        console.error("Erro ao buscar usuário:", error);
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, []);

  if (loading) {
    return <div className={styles.message}>Carregando dados do usuário...</div>;
  }

  const normalizedRoles = roles.map((r) => String(r || "").replace(/^ROLE_/i, "").toLowerCase());
  if (!normalizedRoles.includes("medico")) {
    return (
      <div className={styles.container}>
        <h3 className={styles.message}>
          Acesso negado: Você não tem permissão para acessar esta página.
        </h3>
      </div>
    );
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

  const cards = [
    {
      title: "Consultar Agendamentos",
      description: "Acompanhe sua agenda clínica, horários e atendimentos marcados.",
      icon: "calendarCheck",
      onClick: () => router.push(`/agendamentosByMedico/${userId}`),
    },
    {
      title: "Meus Pacientes",
      description: "Acesse prontuários, histórico clínico e fichas de atendimento.",
      icon: "paw",
      onClick: () => router.push(`/pacientesByMedico/${userId}`),
    },
    {
      title: "Farmácia (SFAR)",
      description: "Solicitações, kits cirúrgicos, medicamentos controlados e devoluções.",
      icon: "pharmacy",
      badge: "Módulo SFAR",
      onClick: () => router.push("/sfar/medico"),
    },
  ];

  return (
    <section className={styles.container}>
      <header className={styles.welcomeHeader}>
        <span className={styles.welcomeEyebrow}>
          <SfarIcon name="doctor" size={14} />
          <span>Painel do Médico Veterinário</span>
        </span>
        <h1 className={styles.welcomeTitle}>
          {userName ? `Olá, Dr(a). ${userName}` : "Bem-vindo ao GestãoHVU"}
        </h1>
        <p className={styles.welcomeSubtitle}>
          Selecione uma área abaixo para iniciar o atendimento clínico ou acessar a Farmácia Hospitalar.
        </p>
      </header>

      <div className={styles.cardsGrid}>
        {cards.map((card) => (
          <button
            key={card.title}
            type="button"
            className={styles.card}
            onClick={card.onClick}
          >
            <div className={styles.cardTop}>
              <span className={styles.iconCircle}>
                <SfarIcon name={card.icon} size={26} />
              </span>
              {card.badge && <span className={styles.cardBadge}>{card.badge}</span>}
            </div>
            <div className={styles.cardBody}>
              <h2 className={styles.cardTitle}>{card.title}</h2>
              <p className={styles.cardDescription}>{card.description}</p>
            </div>
            <span className={styles.cardFooter}>
              <span>Acessar</span>
              <SfarIcon name="arrowRight" size={14} />
            </span>
          </button>
        ))}
      </div>
    </section>
  );
}

export default MainScreenMedico;
