import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import SolicitacoesListManager from "../../../../src/sfar/solicitacao/components/SolicitacoesListManager";

export default function SfarFarmaceuticoSolicitacoesPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <SolicitacoesListManager role="farmaceutico" />
    </SfarLayout>
  );
}
