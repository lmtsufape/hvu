import React from 'react';
import { Header03 } from '../../src/components/Header';
import { SubHeader } from '../../src/components/SubHeader';
import UpdateProduto from '../../src/components/UpdateProduto';
import Footer from '../../src/components/Footer';
import '@/styles/styles.css';

function UpdateProdutoPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <UpdateProduto />
      </div>
      <Footer />
    </div>
  );
}

export default UpdateProdutoPage;
