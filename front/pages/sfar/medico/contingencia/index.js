import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import NovaSolicitacaoEspecialForm from "../../../../src/sfar/solicitacao/components/NovaSolicitacaoEspecialForm";

export default function SfarMedicoContingenciaPage() {
  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      {({ usuario }) => <NovaSolicitacaoEspecialForm modo="contingencia" usuario={usuario} />}
    </SfarLayout>
  );
}
