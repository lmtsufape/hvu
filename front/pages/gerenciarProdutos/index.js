import { Header03 } from '../../src/components/Header';
import { SubHeader } from '../../src/components/SubHeader';
import GerenciarProdutos from '../../src/components/GerenciarProdutos';
import Footer from '../../src/components/Footer';
import '@/styles/styles.css';

function GerenciarProdutosPage() {
  return (
    <div className="divPai">
      <Header03 />
      <SubHeader />
      <div className="flexStyle">
        <GerenciarProdutos />
      </div>
      <Footer />
    </div>
  );
}

export default GerenciarProdutosPage;
