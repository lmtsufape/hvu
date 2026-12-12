import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import RelatoriosSfarManager from "../../../../src/sfar/relatorio/components/RelatoriosSfarManager";

export default function SfarFarmaceuticoRelatoriosPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <RelatoriosSfarManager />
    </SfarLayout>
  );
}
