import React from "react";
import { useRouter } from "next/router";
import { Header02 } from "@/components/Header";
import { SubHeader } from "../../src/components/SubHeader";
import Footer from "@/components/Footer";
import "@/styles/styles.css";
import FichaSolicitacaoExame from "@/components/Fichas/SolicitacaoDeExame";

function SolicitacaoDeExamepage() {
  const router = useRouter();
  const animalId = router.isReady ? router.query.animalId : undefined;
  const fichaId = router.isReady ? router.query.fichaId : undefined;
  const modo = router.isReady ? router.query.modo : undefined;

    return(
        <div className="divPai">
            < Header02 />
            < SubHeader />
            <div className="flexStyle">
                <FichaSolicitacaoExame animalId={animalId} fichaId={fichaId} modo={modo} />
            </div>
            < Footer />
        </div>
    );
}

export default SolicitacaoDeExamepage;