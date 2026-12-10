import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import ProdutosManager from "../../../../src/sfar/produto/components/ProdutosManager";

export default function SfarProdutosPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <ProdutosManager />
    </SfarLayout>
  );
}
