import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import FornecedoresManager from "../../../../src/sfar/fornecedor/components/FornecedoresManager";

export default function SfarFornecedoresPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <FornecedoresManager />
    </SfarLayout>
  );
}
