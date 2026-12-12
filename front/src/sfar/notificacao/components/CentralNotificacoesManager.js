import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/router";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  StatusBadge,
  FilterBar,
  DataTable,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import {
  listarMinhasNotificacoes,
  marcarNotificacaoComoLida,
  marcarTodasNotificacoesComoLidas,
} from "../services/notificacaoService";
import { resolverDestinoNotificacao } from "./NotificacaoDropdown";
import { formatDateTimeBr, extractApiErrorMessage } from "../../solicitacao/utils/solicitacaoUtils";

const TIPO_META = {
  SOLICITACAO: { label: "Solicitação", tone: "info", icon: "clipboardList" },
  ESTOQUE_BAIXO: { label: "Estoque Baixo", tone: "warning", icon: "warning" },
  LOTE_VENCIMENTO: { label: "Validade de Lote", tone: "danger", icon: "calendarXmark" },
  CONTINGENCIA: { label: "Contingência", tone: "warning", icon: "bolt" },
  DEVOLUCAO_KIT: { label: "Devolução / Kit", tone: "purple", icon: "rotateLeft" },
};

function CentralNotificacoesManager({ role = "farmaceutico" }) {
  const router = useRouter();
  const [notificacoes, setNotificacoes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [statusFiltro, setStatusFiltro] = useState("TODAS");
  const [termo, setTermo] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  const carregar = useCallback(async () => {
    setLoading(true);
    try {
      const lista = await listarMinhasNotificacoes({
        status: statusFiltro,
        termo,
        limite: 150,
      });
      setNotificacoes(Array.isArray(lista) ? lista : []);
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível carregar as notificações."));
    } finally {
      setLoading(false);
    }
  }, [statusFiltro, termo]);

  useEffect(() => {
    const t = setTimeout(() => carregar(), 200);
    return () => clearTimeout(t);
  }, [carregar]);

  const handleMarcarLida = async (notif) => {
    if (notif.lida || isSubmitting) return;
    setIsSubmitting(true);
    try {
      await marcarNotificacaoComoLida(notif.id);
      setNotificacoes((prev) =>
        prev.map((n) => (n.id === notif.id ? { ...n, lida: true } : n))
      );
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível marcar a notificação como lida."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleMarcarTodas = async () => {
    if (isSubmitting) return;
    setIsSubmitting(true);
    try {
      await marcarTodasNotificacoesComoLidas();
      toast.success("Todas as notificações foram marcadas como lidas.");
      await carregar();
    } catch (error) {
      toast.error(extractApiErrorMessage(error, "Não foi possível atualizar as notificações."));
    } finally {
      setIsSubmitting(false);
    }
  };

  const naoLidasCount = notificacoes.filter((n) => !n.lida).length;

  const columns = [
    {
      key: "dataCriacao",
      label: "Data / Hora",
      render: (row) => (
        <span style={{ whiteSpace: "nowrap", fontSize: 13 }}>{formatDateTimeBr(row.dataCriacao)}</span>
      ),
    },
    {
      key: "tipoReferencia",
      label: "Categoria",
      render: (row) => {
        const meta = TIPO_META[row.tipoReferencia] || {
          label: row.tipoReferencia,
          tone: "neutral",
          icon: "bell",
        };
        return (
          <StatusBadge tone={meta.tone} icon={meta.icon}>
            {meta.label}
          </StatusBadge>
        );
      },
    },
    {
      key: "mensagem",
      label: "Mensagem",
      render: (row) => (
        <div>
          <div style={{ fontWeight: row.lida ? 500 : 700, color: "#111827" }}>{row.titulo}</div>
          <div style={{ fontSize: 13, color: "#4B5563", marginTop: 2 }}>{row.mensagem}</div>
        </div>
      ),
    },
    {
      key: "lida",
      label: "Situação",
      render: (row) => (
        <StatusBadge tone={row.lida ? "neutral" : "success"} icon={row.lida ? "circleCheck" : "bell"}>
          {row.lida ? "Lida" : "Não lida"}
        </StatusBadge>
      ),
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) => (
        <div className={ui.actionsCell}>
          {!row.lida && (
            <button
              type="button"
              className={ui.iconBtn}
              title="Marcar como lida"
              onClick={() => handleMarcarLida(row)}
            >
              <SfarIcon name="check" size={14} />
            </button>
          )}
          <button
            type="button"
            className={ui.iconBtn}
            title="Abrir referência"
            onClick={async () => {
              if (!row.lida) {
                await handleMarcarLida(row);
              }
              router.push(resolverDestinoNotificacao(row, role));
            }}
          >
            <SfarIcon name="eye" size={14} />
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="bell"
        title="Central de Notificações"
        subtitle={
          naoLidasCount > 0
            ? `Você possui ${naoLidasCount} notificação(ões) não lida(s).`
            : "Acompanhe alertas de solicitações, prazos, devoluções e estoque."
        }
        actions={
          <SfarButton
            variant="secondary"
            icon="check"
            disabled={isSubmitting || naoLidasCount === 0}
            onClick={handleMarcarTodas}
          >
            Marcar todas como lidas
          </SfarButton>
        }
      />

      <FilterBar>
        <div className={ui.searchInputWrap}>
          <span className={ui.searchIcon}>
            <SfarIcon name="search" size={14} />
          </span>
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Pesquisar por título, protocolo ou mensagem..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
          />
        </div>

        <select
          className={ui.selectInput}
          aria-label="Filtrar por leitura"
          value={statusFiltro}
          onChange={(e) => setStatusFiltro(e.target.value)}
        >
          <option value="TODAS">Todas</option>
          <option value="NAO_LIDAS">Não lidas</option>
          <option value="LIDAS">Lidas</option>
        </select>
      </FilterBar>

      <DataTable
        columns={columns}
        data={notificacoes}
        loading={loading}
        emptyTitle="Nenhuma notificação encontrada"
        emptyDescription="Quando houver movimentações relevantes na farmácia, elas aparecerão aqui."
      />
    </>
  );
}

export default CentralNotificacoesManager;
