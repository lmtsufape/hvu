import React, { useCallback, useEffect, useMemo, useState } from "react";
import { toast } from "react-toastify";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  PageHeader,
  SfarButton,
  KpiCard,
  StatusBadge,
  FilterBar,
  DataTable,
  sfarUiStyles as ui,
} from "../../shared/components/SfarUi";
import { listarFarmaceuticos } from "../services/farmaceuticoService";
import { extractApiErrorMessage } from "../utils/farmaceuticoUtils";
import FarmaceuticoFormModal from "./FarmaceuticoFormModal";

function FarmaceuticosManager() {
  const [farmaceuticos, setFarmaceuticos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [termo, setTermo] = useState("");
  const [formOpen, setFormOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);

  const carregarFarmaceuticos = useCallback(async () => {
    setLoading(true);
    try {
      const data = await listarFarmaceuticos();
      setFarmaceuticos(Array.isArray(data) ? data : []);
    } catch (error) {
      toast.error(
        extractApiErrorMessage(
          error,
          "Não foi possível carregar a equipe de farmacêuticos."
        )
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    carregarFarmaceuticos();
  }, [carregarFarmaceuticos]);

  const filtrados = useMemo(() => {
    const q = termo.trim().toLowerCase();
    if (!q) return farmaceuticos;
    return farmaceuticos.filter((f) => {
      const nome = String(f.nome || "").toLowerCase();
      const email = String(f.email || "").toLowerCase();
      const crf = String(f.crf || "").toLowerCase();
      return nome.includes(q) || email.includes(q) || crf.includes(q);
    });
  }, [farmaceuticos, termo]);

  const abrirNovo = () => {
    setEditingId(null);
    setFormOpen(true);
  };

  const abrirEdicao = (id) => {
    setEditingId(id);
    setFormOpen(true);
  };

  const columns = [
    {
      key: "nome",
      label: "Farmacêutico(a)",
      render: (row) => (
        <div style={{ fontWeight: 600, color: "var(--sfar-text-primary)" }}>
          {row.nome}
        </div>
      ),
    },
    {
      key: "crf",
      label: "CRF",
      render: (row) => (
        <StatusBadge tone="info" icon="shield">
          {row.crf}
        </StatusBadge>
      ),
    },
    {
      key: "email",
      label: "E-mail",
      render: (row) => row.email || "—",
    },
    {
      key: "acoes",
      label: "Ações",
      align: "right",
      render: (row) => (
        <div className={ui.actionGroup}>
          <button
            type="button"
            className={ui.iconButton}
            title="Editar farmacêutico"
            aria-label={`Editar ${row.nome}`}
            onClick={() => abrirEdicao(row.id)}
          >
            <SfarIcon name="edit" size={14} />
          </button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        icon="doctor"
        title="Equipe Farmacêutica (SFAR)"
        subtitle="Gerencie os farmacêuticos habilitados com registro no CRF para operar a Farmácia Hospitalar."
        actions={
          <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
            Novo Farmacêutico
          </SfarButton>
        }
      />

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit, minmax(240px, 1fr))",
          gap: 16,
          marginBottom: 20,
        }}
      >
        <KpiCard
          label="Farmacêuticos cadastrados"
          value={farmaceuticos.length}
          hint="Profissionais ativos na SFAR"
          icon="doctor"
          tone="primary"
        />
        <KpiCard
          label="Resultados exibidos"
          value={filtrados.length}
          hint={termo.trim() ? "Filtro de busca aplicado" : "Equipe completa"}
          icon="search"
          tone="info"
        />
      </div>

      <FilterBar>
        <div className={ui.searchWrap}>
          <SfarIcon name="search" size={14} className={ui.searchIcon} />
          <input
            type="text"
            className={ui.searchInput}
            placeholder="Buscar por nome, CRF ou e-mail..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
            aria-label="Buscar farmacêuticos"
          />
        </div>

        {termo && (
          <SfarButton
            variant="ghost"
            icon="close"
            onClick={() => setTermo("")}
          >
            Limpar
          </SfarButton>
        )}
      </FilterBar>

      <DataTable
        columns={columns}
        rows={filtrados}
        loading={loading}
        emptyTitle="Nenhum farmacêutico encontrado"
        emptyDescription={
          termo.trim()
            ? "Nenhum profissional corresponde ao filtro informado."
            : "Cadastre o primeiro membro da equipe farmacêutica para habilitar o acesso."
        }
        emptyAction={
          !termo.trim() && (
            <SfarButton variant="primary" icon="plus" onClick={abrirNovo}>
              Cadastrar Farmacêutico
            </SfarButton>
          )
        }
      />

      <FarmaceuticoFormModal
        open={formOpen}
        farmaceuticoId={editingId}
        onClose={() => setFormOpen(false)}
        onSaved={carregarFarmaceuticos}
      />
    </>
  );
}

export default FarmaceuticosManager;
