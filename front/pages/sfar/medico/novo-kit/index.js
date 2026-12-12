import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import NovaSolicitacaoEspecialForm from "../../../../src/sfar/solicitacao/components/NovaSolicitacaoEspecialForm";

export default function SfarMedicoNovoKitPage() {
  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      {({ usuario }) => <NovaSolicitacaoEspecialForm modo="kit" usuario={usuario} />}
    </SfarLayout>
  );
}
