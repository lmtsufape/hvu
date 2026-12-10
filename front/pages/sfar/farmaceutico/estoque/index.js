import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import AnaliseEstoqueManager from "../../../../src/sfar/estoque/components/AnaliseEstoqueManager";

export default function SfarEstoquePage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <AnaliseEstoqueManager />
    </SfarLayout>
  );
}
