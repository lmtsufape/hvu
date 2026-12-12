import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import SolicitacoesListManager from "../../../../src/sfar/solicitacao/components/SolicitacoesListManager";

export default function SfarMedicoSolicitacoesPage() {
  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      <SolicitacoesListManager role="medico" />
    </SfarLayout>
  );
}
