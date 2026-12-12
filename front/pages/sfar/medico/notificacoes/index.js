import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import CentralNotificacoesManager from "../../../../src/sfar/notificacao/components/CentralNotificacoesManager";

export default function SfarMedicoNotificacoesPage() {
  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      <CentralNotificacoesManager role="medico" />
    </SfarLayout>
  );
}
