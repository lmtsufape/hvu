import React from 'react';
import { Header03 } from '../../src/components/Header';
import { SubHeader } from '../../src/components/SubHeader';
import CreateFornecedor from '../../src/components/CreateFornecedor';
import Footer from '../../src/components/Footer';
import '@/styles/styles.css';

function CreateFornecedorPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <CreateFornecedor />
      </div>
      <Footer />
    </div>
  );
}

export default CreateFornecedorPage;
