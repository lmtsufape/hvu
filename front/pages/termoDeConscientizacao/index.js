import React from "react";
import { Header03 } from "@/components/Header";
import { SubHeader } from "../../src/components/SubHeader";
import Footer from "@/components/Footer";
import "@/styles/styles.css";
import TermoDeConcientizacao from "@/components/Fichas/TermoDeConscientizacao";

function TermoDeConcientizacaoPage() {
    return(
        <div className="divPai">
            < Header03 />
            < SubHeader />
            <div className="flexStyle">
                <TermoDeConcientizacao />
            </div>
            < Footer />
        </div>
    );
}

export default TermoDeConcientizacaoPage;