import React from "react";
import SfarIcon from "../../shared/components/SfarIcon";
import {
  formatDateTimeLocalBr,
  formatHoraPtBr,
} from "../utils/configuracaoSfarUtils";

function ExpedienteStatusBanner({ expediente, showHorarioPadrao = true }) {
  if (!expediente) {
    return null;
  }

  const inicioManha = formatHoraPtBr(expediente.inicioManha, "07h30");
  const fimManha = formatHoraPtBr(expediente.fimManha, "12h00");
  const inicioTarde = formatHoraPtBr(expediente.inicioTarde, "13h00");
  const fimTarde = formatHoraPtBr(expediente.fimTarde, "16h30");

  const foraExpediente = expediente.emExpedienteAgora === false;
  const feriadoOuRecesso = Boolean(expediente.feriadoOuRecessoHoje);

  if (foraExpediente) {
    const titulo = feriadoOuRecesso
      ? `Farmácia fechada hoje — ${expediente.descricaoFeriadoHoje || "Feriado / Recesso"}`
      : !expediente.diaUtilHoje
        ? "Farmácia fechada — Dia não útil"
        : "Farmácia fora do horário de expediente";

    return (
      <div
        role="status"
        style={{
          display: "flex",
          alignItems: "flex-start",
          gap: 12,
          padding: "14px 18px",
          borderRadius: "var(--sfar-radius-md)",
          border: feriadoOuRecesso
            ? "1px solid #FECACA"
            : "1px solid #FDE68A",
          background: feriadoOuRecesso ? "#FEF2F2" : "#FFFBEB",
          color: feriadoOuRecesso ? "#991B1B" : "#92400E",
          marginBottom: 20,
          fontSize: "0.9rem",
          lineHeight: 1.5,
        }}
      >
        <div style={{ marginTop: 2, flexShrink: 0 }}>
          <SfarIcon name={feriadoOuRecesso ? "calendarXmark" : "clock"} size={18} />
        </div>
        <div>
          <strong style={{ display: "block", marginBottom: 2 }}>{titulo}</strong>
          <span>
            {expediente.motivoForaExpediente ||
              "O atendimento regular da farmácia não está ativo no momento."}
            {expediente.proximoInicioExpediente
              ? ` Próximo expediente previsto: ${formatDateTimeLocalBr(expediente.proximoInicioExpediente)}.`
              : ""}
            {` Expediente regular: seg–sex, ${inicioManha} às ${fimManha} e ${inicioTarde} às ${fimTarde}.`}
          </span>
        </div>
      </div>
    );
  }

  if (!showHorarioPadrao) {
    return null;
  }

  return (
    <div
      style={{
        display: "flex",
        alignItems: "center",
        gap: 12,
        padding: "12px 16px",
        borderRadius: "var(--sfar-radius-md)",
        border: "1px solid var(--sfar-border)",
        background: "var(--sfar-bg-subtle)",
        color: "var(--sfar-text-secondary)",
        marginBottom: 20,
        fontSize: "0.88rem",
      }}
    >
      <SfarIcon name="circleInfo" size={16} />
      <span>
        <strong>Expediente da Farmácia:</strong> segunda a sexta-feira, das {inicioManha} às{" "}
        {fimManha} e das {inicioTarde} às {fimTarde}. Solicitações fora do expediente são
        encaminhadas para o próximo dia útil.
      </span>
    </div>
  );
}

export default ExpedienteStatusBanner;
