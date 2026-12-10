import React from "react";
import { useRouter } from "next/router";
import { Header03 } from "@/components/Header";
import { SubHeader } from "../../src/components/SubHeader";
import Footer from "@/components/Footer";
import "@/styles/styles.css";
import UpdateRetornoClinicoSil from "@/components/Fichas/UpdateRetornoClinicoSil";
import { SubHeaderGeral } from "../../src/components/Lapa/SubHeader";
import { getRoles } from "../../services/userService";

function UpdateRetornoClinicoSilPage() {
  const router = useRouter();
  const animalId = router.isReady ? router.query.animalId : undefined;
  const fichaId = router.isReady ? router.query.fichaId : undefined;
  const modo = router.isReady ? router.query.modo : undefined;

    const role = getRoles();

    return(
        <div className="divPai">
            < Header03 />

            {role.includes("medico") ? (
                <SubHeader />
            ) : role.includes("patologista") ? (
                <SubHeaderGeral />
            ) : null}

            <div className="flexStyle">
                <UpdateRetornoClinicoSil animalId={animalId} fichaId={fichaId} modo={modo} />
            </div>
            < Footer />
        </div>
    );
}

export default UpdateRetornoClinicoSilPage;
