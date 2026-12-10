import React from "react";
import { useRouter } from "next/router";
import { Header03 } from "@/components/Header";
import { SubHeader } from "../../src/components/SubHeader";
import Footer from "@/components/Footer";
import "@/styles/styles.css";
import FichaSolicitacaoCitologia from "@/components/Fichas/FichaSolicitacaoCitologia";

function FichaSolicitacaoCitologiaPage() {
  const router = useRouter();
  const animalId = router.isReady ? router.query.animalId : undefined;
  const fichaId = router.isReady ? router.query.fichaId : undefined;
  const modo = router.isReady ? router.query.modo : undefined;

    return(
        <div className="divPai">
            < Header03 />
            < SubHeader />
            <div className="flexStyle">
                <FichaSolicitacaoCitologia animalId={animalId} fichaId={fichaId} modo={modo} />
            </div>
            < Footer />
        </div>
    );
}

export default FichaSolicitacaoCitologiaPage;