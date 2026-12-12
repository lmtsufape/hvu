import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import CentralNotificacoesManager from "../../../../src/sfar/notificacao/components/CentralNotificacoesManager";

export default function SfarFarmaceuticoNotificacoesPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <CentralNotificacoesManager role="farmaceutico" />
    </SfarLayout>
  );
}
