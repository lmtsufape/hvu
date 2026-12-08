import React from 'react';
import { Header03 } from '../../src/components/Header';
import { SubHeader } from '../../src/components/SubHeader';
import UpdateFornecedor from '../../src/components/UpdateFornecedor';
import Footer from '../../src/components/Footer';
import '@/styles/styles.css';

function UpdateFornecedorPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <UpdateFornecedor />
      </div>
      <Footer />
    </div>
  );
}

export default UpdateFornecedorPage;
