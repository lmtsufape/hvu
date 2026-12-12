import React from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import SolicitacaoDetalheView from "../../../../src/sfar/solicitacao/components/SolicitacaoDetalheView";

export default function SfarFarmaceuticoSolicitacaoDetalhePage() {
  const router = useRouter();
  const solicitacaoId = router.isReady ? router.query.id : null;

  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <SolicitacaoDetalheView solicitacaoId={solicitacaoId} role="farmaceutico" />
    </SfarLayout>
  );
}
