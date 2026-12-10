import React from "react";
import { Header02 } from "@/components/Header";
import Footer from "@/components/Footer";
import "@/styles/styles.css";
import Contato from "@/components/ContatoForm";

function ContatoPage() {
  return (
    <div className="divPai">
      <Header02 />
      <div className="flexStyle" style={{ justifyContent: "flex-start" }}>
        <Contato />
      </div>
      <Footer />
    </div>
  );
}

export default ContatoPage;
