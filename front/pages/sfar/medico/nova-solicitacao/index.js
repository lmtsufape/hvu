import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import NovaSolicitacaoGeralForm from "../../../../src/sfar/solicitacao/components/NovaSolicitacaoGeralForm";

export default function SfarMedicoNovaSolicitacaoPage() {
  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      {({ usuario }) => <NovaSolicitacaoGeralForm usuario={usuario} />}
    </SfarLayout>
  );
}
