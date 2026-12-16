import React from "react";
import { Header03 } from "../../src/components/Header";
import { SubHeader } from "../../src/components/SubHeader";
import Footer from "../../src/components/Footer";
import UpdateMeuPerfil from "../../src/components/UpdateMeuPerfil";
import "@/styles/styles.css";

function UpdateMeuPerfilPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <UpdateMeuPerfil />
      </div>
      <Footer />
    </div>
  );
}

export default UpdateMeuPerfilPage;
