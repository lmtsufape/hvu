import React, { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/router";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  contarNotificacoesNaoLidas,
  listarMinhasNotificacoes,
  marcarNotificacaoComoLida,
  marcarTodasNotificacoesComoLidas,
} from "../services/notificacaoService";
import { formatDateTimeBr } from "../../solicitacao/utils/solicitacaoUtils";

export function resolverDestinoNotificacao(notif, role) {
  const isFarmaceutico = role === "farmaceutico";
  if (!notif) return isFarmaceutico ? "/sfar/farmaceutico/notificacoes" : "/sfar/medico/notificacoes";

  if (
    isFarmaceutico &&
    (notif.tipoReferencia === "ESTOQUE_BAIXO" || notif.tipoReferencia === "LOTE_VENCIMENTO")
  ) {
    return "/sfar/farmaceutico/estoque";
  }
  if (notif.referenciaId) {
    return isFarmaceutico
      ? `/sfar/farmaceutico/solicitacoes/${notif.referenciaId}`
      : `/sfar/medico/solicitacoes/${notif.referenciaId}`;
  }
  return isFarmaceutico ? "/sfar/farmaceutico/notificacoes" : "/sfar/medico/notificacoes";
}

function NotificacaoDropdown({ role = "farmaceutico" }) {
  const router = useRouter();
  const containerRef = useRef(null);
  const [open, setOpen] = useState(false);
  const [naoLidas, setNaoLidas] = useState(0);
  const [recentes, setRecentes] = useState([]);
  const [carregando, setCarregando] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const atualizarContador = useCallback(async () => {
    try {
      const data = await contarNotificacoesNaoLidas();
      setNaoLidas(Number(data?.naoLidas || 0));
    } catch {
      // Silencioso
    }
  }, []);

  useEffect(() => {
    atualizarContador();
    const interval = setInterval(atualizarContador, 45000);
    return () => clearInterval(interval);
  }, [atualizarContador, router.asPath]);

  useEffect(() => {
    if (!open) return;
    let active = true;
    setCarregando(true);
    listarMinhasNotificacoes({ status: "TODAS", limite: 6 })
      .then((lista) => {
        if (active) setRecentes(Array.isArray(lista) ? lista : []);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setCarregando(false);
      });
    return () => {
      active = false;
    };
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const onClickOutside = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) {
        setOpen(false);
      }
    };
    document.addEventListener("mousedown", onClickOutside);
    return () => document.removeEventListener("mousedown", onClickOutside);
  }, [open]);

  const handleAbrirNotificacao = async (notif) => {
    if (isSubmitting) return;
    setIsSubmitting(true);
    setOpen(false);
    try {
      if (!notif.lida) {
        try {
          await marcarNotificacaoComoLida(notif.id);
          setNaoLidas((prev) => Math.max(0, prev - 1));
        } catch {
          // Silencioso
        }
      }
      router.push(resolverDestinoNotificacao(notif, role));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleLerTodas = async () => {
    if (isSubmitting) return;
    setIsSubmitting(true);
    try {
      await marcarTodasNotificacoesComoLidas();
      setNaoLidas(0);
      setRecentes((prev) => prev.map((n) => ({ ...n, lida: true })));
    } catch {
      // Silencioso
    } finally {
      setIsSubmitting(false);
    }
  };

  const centralHref =
    role === "farmaceutico" ? "/sfar/farmaceutico/notificacoes" : "/sfar/medico/notificacoes";

  return (
    <div ref={containerRef} style={{ position: "relative", display: "inline-flex" }}>
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        aria-label="Abrir notificações da farmácia"
        title="Notificações SFAR"
        style={{
          position: "relative",
          display: "inline-flex",
          alignItems: "center",
          gap: 8,
          background: "#FFFFFF",
          border: "1px solid #E5E7EB",
          borderRadius: 10,
          padding: "8px 12px",
          cursor: "pointer",
          color: "#1F2937",
          fontSize: 13,
          fontWeight: 600,
        }}
      >
        <SfarIcon name="bell" size={16} style={{ color: "#327053" }} />
        <span>Notificações</span>
        {naoLidas > 0 && (
          <span
            style={{
              minWidth: 20,
              height: 20,
              borderRadius: 999,
              background: "#DC2626",
              color: "#FFFFFF",
              fontSize: 11,
              fontWeight: 700,
              display: "inline-flex",
              alignItems: "center",
              justifyContent: "center",
              padding: "0 6px",
            }}
          >
            {naoLidas > 99 ? "99+" : naoLidas}
          </span>
        )}
      </button>

      {open && (
        <div
          style={{
            position: "absolute",
            right: 0,
            top: "calc(100% + 8px)",
            width: 360,
            maxWidth: "calc(100vw - 32px)",
            background: "#FFFFFF",
            border: "1px solid #E5E7EB",
            borderRadius: 14,
            boxShadow: "0 12px 32px rgba(15, 23, 42, 0.14)",
            zIndex: 950,
            overflow: "hidden",
          }}
        >
          <div
            style={{
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              padding: "12px 14px",
              borderBottom: "1px solid #F3F4F6",
            }}
          >
            <strong style={{ fontSize: 14, color: "#111827" }}>Notificações Recentes</strong>
            {naoLidas > 0 && (
              <button
                type="button"
                onClick={handleLerTodas}
                style={{
                  border: "none",
                  background: "transparent",
                  color: "#327053",
                  fontSize: 12,
                  fontWeight: 600,
                  cursor: "pointer",
                }}
              >
                Marcar todas como lidas
              </button>
            )}
          </div>

          <div style={{ maxHeight: 320, overflowY: "auto" }}>
            {carregando ? (
              <div style={{ padding: 18, textAlign: "center", fontSize: 13, color: "#6B7280" }}>
                Carregando...
              </div>
            ) : recentes.length === 0 ? (
              <div style={{ padding: 18, textAlign: "center", fontSize: 13, color: "#6B7280" }}>
                Nenhuma notificação registrada.
              </div>
            ) : (
              recentes.map((n) => (
                <button
                  key={n.id}
                  type="button"
                  onClick={() => handleAbrirNotificacao(n)}
                  style={{
                    width: "100%",
                    textAlign: "left",
                    border: "none",
                    borderBottom: "1px solid #F3F4F6",
                    background: n.lida ? "#FFFFFF" : "#EEF8F3",
                    padding: "10px 14px",
                    cursor: "pointer",
                    display: "block",
                  }}
                >
                  <div style={{ display: "flex", justifyContent: "space-between", gap: 8 }}>
                    <span style={{ fontWeight: 600, fontSize: 13, color: "#111827" }}>{n.titulo}</span>
                    {!n.lida && (
                      <span
                        style={{
                          width: 8,
                          height: 8,
                          borderRadius: 999,
                          background: "#327053",
                          flexShrink: 0,
                          marginTop: 5,
                        }}
                      />
                    )}
                  </div>
                  <div style={{ fontSize: 12.5, color: "#4B5563", marginTop: 3 }}>{n.mensagem}</div>
                  <div style={{ fontSize: 11, color: "#9CA3AF", marginTop: 4 }}>
                    {formatDateTimeBr(n.dataCriacao)}
                  </div>
                </button>
              ))
            )}
          </div>

          <div style={{ padding: "10px 14px", borderTop: "1px solid #F3F4F6", textAlign: "center" }}>
            <button
              type="button"
              onClick={() => {
                setOpen(false);
                router.push(centralHref);
              }}
              style={{
                border: "none",
                background: "transparent",
                color: "#327053",
                fontWeight: 600,
                fontSize: 13,
                cursor: "pointer",
              }}
            >
              Ver todas as notificações
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

export default NotificacaoDropdown;
