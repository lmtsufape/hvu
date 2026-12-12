import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import ModelosKitManager from "../../../../src/sfar/solicitacao/components/ModelosKitManager";

export default function SfarFarmaceuticoModelosKitPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <ModelosKitManager />
    </SfarLayout>
  );
}
