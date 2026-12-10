import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import AcessosFisicosManager from "../../../../src/sfar/estoque/components/AcessosFisicosManager";

export default function SfarAcessosFisicosPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <AcessosFisicosManager />
    </SfarLayout>
  );
}
