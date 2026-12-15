import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import MedicosSfarManager from "../../../../src/sfar/medico/components/MedicosSfarManager";

export default function SfarFarmaceuticoMedicosPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <MedicosSfarManager />
    </SfarLayout>
  );
}
