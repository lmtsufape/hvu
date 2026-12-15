import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import ConfiguracoesSfarManager from "../../../../src/sfar/configuracao/components/ConfiguracoesSfarManager";

export default function SfarFarmaceuticoConfiguracoesPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <ConfiguracoesSfarManager />
    </SfarLayout>
  );
}
