import React from "react";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import NovaSolicitacaoEspecialForm from "../../../../src/sfar/solicitacao/components/NovaSolicitacaoEspecialForm";

export default function SfarFarmaceuticoContingenciaPage() {
  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      {({ usuario }) => (
        <NovaSolicitacaoEspecialForm modo="contingencia" role="farmaceutico" usuario={usuario} />
      )}
    </SfarLayout>
  );
}
