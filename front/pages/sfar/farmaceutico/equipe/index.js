import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import FarmaceuticosManager from "../../../../src/sfar/farmaceutico/components/FarmaceuticosManager";

export default function SfarFarmaceuticoEquipePage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <FarmaceuticosManager />
    </SfarLayout>
  );
}
