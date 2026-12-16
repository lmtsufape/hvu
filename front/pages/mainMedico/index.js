import { useEffect, useState } from "react";
import { useRouter } from "next/router";
import { Header03 } from "../../src/components/Header";
import Footer from "../../src/components/Footer";
import { SubHeader } from "../../src/components/SubHeader";
import MainScreenMedico from "../../src/components/MainScreenMedico";
import { consultarEscopoContaSfar } from "../../src/sfar/medico/services/medicoSfarService";
import "@/styles/styles.css";

function MainMedicoPage() {
    const router = useRouter();
    const [redirecionandoSfar, setRedirecionandoSfar] = useState(false);

    useEffect(() => {
        let active = true;
        try {
            if (window.localStorage.getItem("sfar_somente_farmacia") === "true") {
                setRedirecionandoSfar(true);
            }
        } catch {
            // Ignora erro de storage
        }

        consultarEscopoContaSfar()
            .then((escopo) => {
                if (!active) return;
                const somenteFarmacia = Boolean(escopo?.somenteFarmacia);
                try {
                    window.localStorage.setItem(
                        "sfar_somente_farmacia",
                        String(somenteFarmacia)
                    );
                } catch {
                    // Ignora erro de storage
                }
                if (somenteFarmacia) {
                    setRedirecionandoSfar(true);
                    router.replace("/sfar/medico");
                } else {
                    setRedirecionandoSfar(false);
                }
            })
            .catch(() => {
                if (active) {
                    setRedirecionandoSfar(false);
                }
            });

        return () => {
            active = false;
        };
    }, [router]);

    if (redirecionandoSfar) {
        return null;
    }

    return (
        <>
        <div className="divPai">
            < Header03 />
            < SubHeader />
            <div className="flexStyle">
                <MainScreenMedico />
            </div>
            < Footer />
        </div>

        </>
    );
}

export default MainMedicoPage;
