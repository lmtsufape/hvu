import React, { useState } from "react";
import { useRouter } from "next/router";
import { Slide, ToastContainer } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import AppSidebar from "../../../components/AppSidebar";
import Footer from "../../../components/Footer";
import "../styles/sfarTokens.css";
import { useSfarAuth } from "../hooks/useSfarAuth";
import SfarIcon from "./SfarIcon";
import AlterarMinhaSenhaModal from "./AlterarMinhaSenhaModal";
import NotificacaoDropdown from "../../notificacao/components/NotificacaoDropdown";
import styles from "./SfarLayout.module.css";

function SfarLayout({
  allowedRoles = ["farmaceutico"],
  navRole = "farmaceutico",
  children,
}) {
  const router = useRouter();
  const auth = useSfarAuth(allowedRoles);
  const [senhaModalOpen, setSenhaModalOpen] = useState(false);
  const showSidebar = auth.authenticated && auth.authorized;

  const renderContent = () => {
    if (auth.loading) {
      return (
        <div className={styles.stateCard}>
          <div className={styles.stateIcon}>
            <SfarIcon name="clock" size={24} />
          </div>
          <h2 className={styles.stateTitle}>Carregando módulo SFAR</h2>
          <p className={styles.stateDescription}>
            Verificando credenciais e permissões de acesso à Farmácia Hospitalar.
          </p>
        </div>
      );
    }

    if (!auth.authenticated) {
      return (
        <div className={styles.stateCard}>
          <div className={`${styles.stateIcon} ${styles.stateIconDanger}`}>
            <SfarIcon name="lock" size={24} />
          </div>
          <h2 className={styles.stateTitle}>Sessão não autenticada</h2>
          <p className={styles.stateDescription}>
            Faça login para acessar o módulo de Farmácia Hospitalar (SFAR).
          </p>
          <button
            type="button"
            className={styles.stateAction}
            onClick={() => router.push("/")}
          >
            <SfarIcon name="arrowLeft" size={14} />
            <span>Ir para login</span>
          </button>
        </div>
      );
    }

    if (!auth.authorized) {
      return (
        <div className={styles.stateCard}>
          <div className={`${styles.stateIcon} ${styles.stateIconDanger}`}>
            <SfarIcon name="ban" size={24} />
          </div>
          <h2 className={styles.stateTitle}>Acesso negado</h2>
          <p className={styles.stateDescription}>
            Seu perfil não possui permissão para acessar esta área do módulo SFAR.
          </p>
          <button
            type="button"
            className={styles.stateAction}
            onClick={() => router.back()}
          >
            <SfarIcon name="arrowLeft" size={14} />
            <span>Voltar</span>
          </button>
        </div>
      );
    }

    return typeof children === "function" ? children(auth) : children;
  };

  return (
    <div className={styles.pageShell}>
      {showSidebar && (
        <AppSidebar forcedRole={navRole} forcedUsuario={auth.usuario} />
      )}

      <main className={styles.mainArea}>
        {showSidebar && (
          <div
            style={{
              display: "flex",
              justifyContent: "flex-end",
              alignItems: "center",
              gap: 10,
              marginBottom: 12,
            }}
          >
            <button
              type="button"
              onClick={() => setSenhaModalOpen(true)}
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: 6,
                padding: "7px 12px",
                borderRadius: "var(--sfar-radius-md)",
                border: "1px solid var(--sfar-border)",
                background: "var(--sfar-bg-surface)",
                color: "var(--sfar-text-secondary)",
                fontSize: "0.82rem",
                fontWeight: 500,
                cursor: "pointer",
              }}
              title="Alterar minha senha de acesso"
            >
              <SfarIcon name="key" size={13} />
              <span>Alterar senha</span>
            </button>
            <NotificacaoDropdown role={navRole} />
          </div>
        )}
        {renderContent()}
      </main>

      <AlterarMinhaSenhaModal
        open={senhaModalOpen}
        onClose={() => setSenhaModalOpen(false)}
      />

      <div className={styles.footerWrap}>
        <Footer />
      </div>

      <ToastContainer
        position="top-right"
        autoClose={3000}
        hideProgressBar
        newestOnTop={false}
        closeOnClick
        transition={Slide}
        pauseOnFocusLoss
        draggable
        pauseOnHover
        theme="colored"
      />
    </div>
  );
}

export default SfarLayout;
