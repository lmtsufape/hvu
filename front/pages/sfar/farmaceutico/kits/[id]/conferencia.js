import React from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../../../src/sfar/shared/components/SfarLayout";
import ConferenciaDevolucaoManager from "../../../../../src/sfar/solicitacao/components/ConferenciaDevolucaoManager";

export default function SfarFarmaceuticoConferenciaKitPage() {
  const router = useRouter();
  const solicitacaoId = router.isReady ? router.query.id : null;

  return (
    <SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">
      <ConferenciaDevolucaoManager solicitacaoId={solicitacaoId} />
    </SfarLayout>
  );
}
