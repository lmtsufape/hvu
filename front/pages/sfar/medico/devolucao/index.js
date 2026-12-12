import React from "react";
import { useRouter } from "next/router";
import SfarLayout from "../../../../src/sfar/shared/components/SfarLayout";
import RegistrarDevolucaoMedicoForm from "../../../../src/sfar/solicitacao/components/RegistrarDevolucaoMedicoForm";

export default function SfarMedicoDevolucaoPage() {
  const router = useRouter();
  const initialSolicitacaoId = router.isReady ? router.query.solicitacaoId || null : null;

  return (
    <SfarLayout allowedRoles={["medico"]} navRole="medico">
      <RegistrarDevolucaoMedicoForm initialSolicitacaoId={initialSolicitacaoId} />
    </SfarLayout>
  );
}
