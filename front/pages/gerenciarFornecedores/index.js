import { Header03 } from '../../src/components/Header';
import { SubHeader } from '../../src/components/SubHeader';
import GerenciarFornecedores from '../../src/components/GerenciarFornecedores';
import Footer from '../../src/components/Footer';
import '@/styles/styles.css';

function GerenciarFornecedoresPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <GerenciarFornecedores />
      </div>
      <Footer />
    </div>
  );
}

export default GerenciarFornecedoresPage;
