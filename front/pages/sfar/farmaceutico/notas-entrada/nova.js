import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import NovaNotaEntradaForm from "../../../../src/sfar/estoque/components/NovaNotaEntradaForm";

export default function SfarNovaNotaEntradaPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <NovaNotaEntradaForm />
    </SfarLayout>
  );
}
