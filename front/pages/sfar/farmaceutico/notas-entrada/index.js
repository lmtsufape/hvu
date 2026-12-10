import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import NotasEntradaManager from "../../../../src/sfar/estoque/components/NotasEntradaManager";

export default function SfarNotasEntradaPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <NotasEntradaManager />
    </SfarLayout>
  );
}
