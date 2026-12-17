import React, { useEffect, useState } from "react";
import SfarIcon from "../../shared/components/SfarIcon";
import { SfarButton, StatusBadge, sfarUiStyles as ui } from "../../shared/components/SfarUi";
import { pesquisarAnimaisSfar } from "../services/solicitacaoService";
import { formatDateBr } from "../utils/solicitacaoUtils";

export const EMPTY_PACIENTE_AVULSO = {
  nome: "",
  codigoProntuario: "",
  especie: "",
  raca: "",
  peso: "",
  sexo: "",
  dataNascimento: "",
  tipo: "",
  alergias: "",
  observacoes: "",
};

function formatPeso(peso) {
  if (peso === null || peso === undefined || peso === "") return null;
  const num = Number(peso);
  if (!Number.isFinite(num) || num <= 0) return null;
  return `${num.toLocaleString("pt-BR", { maximumFractionDigits: 2 })} kg`;
}

export function PacienteDetalheCard({ animal, pacienteAvulso, pacienteAvulsoDados }) {
  if (!animal && !pacienteAvulso && !pacienteAvulsoDados) {
    return (
      <span style={{ color: "var(--sfar-text-secondary)" }}>
        Sem paciente vinculado (uso geral do setor / atividade clínica ou acadêmica)
      </span>
    );
  }

  const isCadastrado = Boolean(animal);
  const nome = isCadastrado ? animal.nome : pacienteAvulsoDados?.nome || pacienteAvulso;
  const prontuario = isCadastrado
    ? animal.codigoProntuario
    : pacienteAvulsoDados?.codigoProntuario;
  const especie = isCadastrado ? animal.especieNome : pacienteAvulsoDados?.especie;
  const raca = isCadastrado ? animal.racaNome : pacienteAvulsoDados?.raca;
  const peso = formatPeso(isCadastrado ? animal.peso : pacienteAvulsoDados?.peso);
  const sexo = isCadastrado ? animal.sexo : pacienteAvulsoDados?.sexo;
  const dataNascimento = isCadastrado
    ? animal.dataNascimento
    : pacienteAvulsoDados?.dataNascimento;
  const castrado = isCadastrado ? animal.castrado : null;
  const tipo = isCadastrado ? animal.tipo : pacienteAvulsoDados?.tipo;
  const alergias = isCadastrado ? animal.alergias : pacienteAvulsoDados?.alergias;
  const observacoes = isCadastrado ? null : pacienteAvulsoDados?.observacoes;

  const itensMeta = [
    prontuario ? { label: "Prontuário", value: prontuario } : null,
    especie ? { label: "Espécie", value: especie } : null,
    raca ? { label: "Raça", value: raca } : null,
    peso ? { label: "Peso", value: peso, destaque: true } : null,
    sexo ? { label: "Sexo", value: sexo } : null,
    dataNascimento ? { label: "Nascimento", value: formatDateBr(dataNascimento) } : null,
    castrado !== null && castrado !== undefined
      ? { label: "Castrado", value: castrado ? "Sim" : "Não" }
      : null,
    tipo ? { label: "Tipo", value: tipo } : null,
  ].filter(Boolean);

  return (
    <div
      style={{
        padding: "12px 14px",
        borderRadius: "var(--sfar-radius-sm)",
        border: "1px solid var(--sfar-border)",
        backgroundColor: "var(--sfar-bg-subtle)",
      }}
    >
      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 8,
          flexWrap: "wrap",
          marginBottom: itensMeta.length > 0 || alergias || observacoes ? 8 : 0,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
          <SfarIcon name="paw" size={15} />
          <strong style={{ color: "var(--sfar-text-primary)" }}>
            {nome || "Paciente informado"}
          </strong>
        </div>
        <StatusBadge tone={isCadastrado ? "success" : "info"}>
          {isCadastrado ? "Cadastrado no HVU" : "Paciente avulso"}
        </StatusBadge>
      </div>

      {itensMeta.length > 0 && (
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(140px, 1fr))",
            gap: "6px 14px",
            fontSize: 13,
          }}
        >
          {itensMeta.map((m) => (
            <div key={m.label}>
              <span style={{ color: "var(--sfar-text-muted)", fontSize: 11.5 }}>{m.label}: </span>
              <strong
                style={{
                  color: m.destaque ? "var(--sfar-primary)" : "var(--sfar-text-primary)",
                }}
              >
                {m.value}
              </strong>
            </div>
          ))}
        </div>
      )}

      {alergias && (
        <div
          style={{
            marginTop: 8,
            padding: "6px 10px",
            borderRadius: 6,
            background: "#FEF2F2",
            border: "1px solid #FECACA",
            color: "#991B1B",
            fontSize: 12.5,
          }}
        >
          <strong>Alergias:</strong> {alergias}
        </div>
      )}

      {observacoes && (
        <div style={{ marginTop: 6, fontSize: 12.5, color: "var(--sfar-text-secondary)" }}>
          <strong>Observações do paciente:</strong> {observacoes}
        </div>
      )}
    </div>
  );
}

function PacienteSolicitacaoSection({
  titulo = "Paciente (opcional)",
  modoPaciente,
  onModoPacienteChange,
  animalSelecionado,
  onSelectAnimal,
  pacienteAvulsoDados,
  onChangePacienteAvulsoDados,
  disabled = false,
}) {
  const [buscaAnimal, setBuscaAnimal] = useState("");
  const [animaisEncontrados, setAnimaisEncontrados] = useState([]);
  const [buscando, setBuscando] = useState(false);

  useEffect(() => {
    if (modoPaciente !== "cadastrado") {
      setAnimaisEncontrados([]);
      return;
    }
    const termo = buscaAnimal.trim();
    if (termo.length < 2) {
      setAnimaisEncontrados([]);
      return;
    }
    const timer = setTimeout(async () => {
      setBuscando(true);
      try {
        const res = await pesquisarAnimaisSfar(termo);
        setAnimaisEncontrados(Array.isArray(res) ? res : []);
      } catch {
        setAnimaisEncontrados([]);
      } finally {
        setBuscando(false);
      }
    }, 250);
    return () => clearTimeout(timer);
  }, [buscaAnimal, modoPaciente]);

  const handleTrocarModo = (novoModo) => {
    if (disabled) return;
    onModoPacienteChange(novoModo);
    if (novoModo !== "cadastrado") {
      onSelectAnimal(null);
      setBuscaAnimal("");
      setAnimaisEncontrados([]);
    }
    if (novoModo !== "avulso") {
      onChangePacienteAvulsoDados({ ...EMPTY_PACIENTE_AVULSO });
    }
  };

  const updateAvulsoField = (field, value) => {
    onChangePacienteAvulsoDados({
      ...(pacienteAvulsoDados || EMPTY_PACIENTE_AVULSO),
      [field]: value,
    });
  };

  const modoBtnStyle = (ativo) => ({
    display: "inline-flex",
    alignItems: "center",
    gap: 6,
    padding: "8px 14px",
    borderRadius: "var(--sfar-radius-md)",
    border: ativo ? "1px solid var(--sfar-primary)" : "1px solid var(--sfar-border)",
    background: ativo ? "var(--sfar-primary-soft)" : "#FFFFFF",
    color: ativo ? "var(--sfar-primary)" : "var(--sfar-text-secondary)",
    fontSize: 13,
    fontWeight: 600,
    cursor: disabled ? "not-allowed" : "pointer",
  });

  return (
    <section
      style={{
        backgroundColor: "#FFFFFF",
        border: "1px solid var(--sfar-border)",
        borderRadius: "var(--sfar-radius-md)",
        padding: 20,
        marginBottom: 20,
        boxShadow: "var(--sfar-shadow-sm)",
      }}
    >
      <h2 style={{ margin: "0 0 10px", fontSize: 16, fontWeight: 700, color: "#111827" }}>
        {titulo}
      </h2>
      <p style={{ margin: "0 0 14px", fontSize: 13, color: "var(--sfar-text-muted)" }}>
        Você pode enviar a solicitação sem vincular paciente (ex.: uso do setor ou aula prática),
        selecionar um animal já cadastrado no HVU ou informar os dados de um paciente avulso
        (todos os campos são opcionais).
      </p>

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 16 }}>
        <button
          type="button"
          style={modoBtnStyle(modoPaciente === "nenhum")}
          disabled={disabled}
          onClick={() => handleTrocarModo("nenhum")}
        >
          <SfarIcon name="ban" size={13} />
          <span>Sem paciente vinculado</span>
        </button>
        <button
          type="button"
          style={modoBtnStyle(modoPaciente === "cadastrado")}
          disabled={disabled}
          onClick={() => handleTrocarModo("cadastrado")}
        >
          <SfarIcon name="paw" size={13} />
          <span>Paciente cadastrado no HVU</span>
        </button>
        <button
          type="button"
          style={modoBtnStyle(modoPaciente === "avulso")}
          disabled={disabled}
          onClick={() => handleTrocarModo("avulso")}
        >
          <SfarIcon name="plus" size={13} />
          <span>Informar paciente avulso</span>
        </button>
      </div>

      {modoPaciente === "cadastrado" && (
        <>
          {animalSelecionado ? (
            <div>
              <PacienteDetalheCard animal={animalSelecionado} />
              <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 10 }}>
                <SfarButton
                  variant="ghost"
                  size="sm"
                  icon="close"
                  disabled={disabled}
                  onClick={() => {
                    onSelectAnimal(null);
                    setBuscaAnimal("");
                  }}
                >
                  Trocar / remover paciente
                </SfarButton>
              </div>
            </div>
          ) : (
            <div>
              <div className={ui.searchInputWrap}>
                <SfarIcon name="search" size={14} className={ui.searchIcon} />
                <input
                  type="text"
                  className={ui.searchInput}
                  placeholder="Digite pelo menos 2 letras do nome do paciente ou código do prontuário..."
                  value={buscaAnimal}
                  onChange={(e) => setBuscaAnimal(e.target.value)}
                  disabled={disabled}
                />
              </div>

              {buscando && (
                <p style={{ fontSize: 12, color: "var(--sfar-text-muted)", margin: "8px 0 0" }}>
                  Buscando pacientes...
                </p>
              )}

              {!buscando && animaisEncontrados.length > 0 && (
                <div
                  style={{
                    marginTop: 8,
                    border: "1px solid var(--sfar-border)",
                    borderRadius: "var(--sfar-radius-sm)",
                    maxHeight: 240,
                    overflowY: "auto",
                  }}
                >
                  {animaisEncontrados.map((animal) => {
                    const pesoFmt = formatPeso(animal.peso);
                    return (
                      <button
                        key={animal.id}
                        type="button"
                        onClick={() => {
                          onSelectAnimal(animal);
                          setAnimaisEncontrados([]);
                          setBuscaAnimal("");
                        }}
                        style={{
                          width: "100%",
                          textAlign: "left",
                          padding: "10px 14px",
                          border: "none",
                          borderBottom: "1px solid var(--sfar-border)",
                          background: "#FFFFFF",
                          cursor: "pointer",
                          display: "flex",
                          justifyContent: "space-between",
                          alignItems: "center",
                          gap: 12,
                        }}
                      >
                        <div>
                          <div>
                            <strong>{animal.nome}</strong>
                            {animal.especieNome ? ` · ${animal.especieNome}` : ""}
                            {animal.racaNome ? ` (${animal.racaNome})` : ""}
                          </div>
                          <div style={{ fontSize: 12, color: "var(--sfar-text-secondary)", marginTop: 2 }}>
                            {[
                              pesoFmt ? `Peso: ${pesoFmt}` : null,
                              animal.sexo ? `Sexo: ${animal.sexo}` : null,
                              animal.alergias ? `Alergias: ${animal.alergias}` : null,
                            ]
                              .filter(Boolean)
                              .join(" · ") || "Sem dados clínicos adicionais"}
                          </div>
                        </div>
                        <span style={{ fontSize: 12, color: "var(--sfar-text-muted)", whiteSpace: "nowrap" }}>
                          {animal.codigoProntuario || "Sem prontuário"}
                        </span>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          )}
        </>
      )}

      {modoPaciente === "avulso" && (
        <div className={ui.formGrid}>
          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Nome / Identificação do Paciente</label>
            <input
              type="text"
              maxLength={120}
              className={ui.formControl}
              placeholder="Ex.: Thor, Canino SRD, Equino baia 3..."
              value={pacienteAvulsoDados?.nome || ""}
              onChange={(e) => updateAvulsoField("nome", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Número do Prontuário</label>
            <input
              type="text"
              maxLength={40}
              className={ui.formControl}
              placeholder="Ex.: 0142 ou 009SIL"
              value={pacienteAvulsoDados?.codigoProntuario || ""}
              onChange={(e) => updateAvulsoField("codigoProntuario", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Espécie</label>
            <input
              type="text"
              maxLength={60}
              className={ui.formControl}
              placeholder="Ex.: Canina, Felina, Equina, Bovina..."
              value={pacienteAvulsoDados?.especie || ""}
              onChange={(e) => updateAvulsoField("especie", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Raça</label>
            <input
              type="text"
              maxLength={80}
              className={ui.formControl}
              placeholder="Ex.: SRD, Labrador, Mangalarga..."
              value={pacienteAvulsoDados?.raca || ""}
              onChange={(e) => updateAvulsoField("raca", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Peso (kg)</label>
            <input
              type="number"
              min="0"
              step="0.01"
              className={ui.formControl}
              placeholder="Ex.: 12.5"
              value={pacienteAvulsoDados?.peso || ""}
              onChange={(e) => updateAvulsoField("peso", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Sexo</label>
            <select
              className={ui.formControl}
              value={pacienteAvulsoDados?.sexo || ""}
              onChange={(e) => updateAvulsoField("sexo", e.target.value)}
              disabled={disabled}
            >
              <option value="">Não informado</option>
              <option value="Macho">Macho</option>
              <option value="Fêmea">Fêmea</option>
              <option value="Indeterminado">Indeterminado</option>
            </select>
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Data de Nascimento</label>
            <input
              type="date"
              className={ui.formControl}
              value={pacienteAvulsoDados?.dataNascimento || ""}
              onChange={(e) => updateAvulsoField("dataNascimento", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={ui.formGroup}>
            <label className={ui.formLabel}>Tipo de Animal</label>
            <select
              className={ui.formControl}
              value={pacienteAvulsoDados?.tipo || ""}
              onChange={(e) => updateAvulsoField("tipo", e.target.value)}
              disabled={disabled}
            >
              <option value="">Não informado</option>
              <option value="COMUM">Comum</option>
              <option value="SILVESTRE">Silvestre</option>
            </select>
          </div>

          <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
            <label className={ui.formLabel}>Alergias Conhecidas</label>
            <input
              type="text"
              maxLength={200}
              className={ui.formControl}
              placeholder="Informe alergias medicamentosas, se houver..."
              value={pacienteAvulsoDados?.alergias || ""}
              onChange={(e) => updateAvulsoField("alergias", e.target.value)}
              disabled={disabled}
            />
          </div>

          <div className={`${ui.formGroup} ${ui.formGroupFull}`}>
            <label className={ui.formLabel}>Observações do Paciente</label>
            <input
              type="text"
              maxLength={300}
              className={ui.formControl}
              placeholder="Informações clínicas adicionais relevantes para a farmácia..."
              value={pacienteAvulsoDados?.observacoes || ""}
              onChange={(e) => updateAvulsoField("observacoes", e.target.value)}
              disabled={disabled}
            />
          </div>
        </div>
      )}
    </section>
  );
}

export default PacienteSolicitacaoSection;
