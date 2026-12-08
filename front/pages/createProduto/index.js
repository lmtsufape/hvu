import React from 'react';
import { Header03 } from '../../src/components/Header';
import { SubHeader } from '../../src/components/SubHeader';
import CreateProduto from '../../src/components/CreateProduto';
import Footer from '../../src/components/Footer';
import '@/styles/styles.css';

function CreateProdutoPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <CreateProduto />
      </div>
      <Footer />
    </div>
  );
}

export default CreateProdutoPage;
