package br.edu.ufape.hvu.sfar.produto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.sfar.produto.application.ProdutoMapper;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.dto.AtualizarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.CriarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoDetalheResponse;

class ProdutoMapperTest {

    private final ProdutoMapper mapper = new ProdutoMapper();

    @Test
    void deveConverterCriarRequestParaEntidadeComFlagsELimites() {
        CriarProdutoRequest request = new CriarProdutoRequest(
                "  MED-002  ",
                "  Tramadol 50mg  ",
                "   ",
                "  Medicamento  ",
                "  AMP  ",
                9.80,
                "  ANVISA-344  ",
                true,
                true,
                20,
                150,
                null
        );

        Produto entity = mapper.toEntity(request);

        assertThat(entity.getCodigo()).isEqualTo("MED-002");
        assertThat(entity.getNome()).isEqualTo("Tramadol 50mg");
        assertThat(entity.getDescricao()).isNull();
        assertThat(entity.getCategoria()).isEqualTo("Medicamento");
        assertThat(entity.getUnidadeMedida()).isEqualTo("AMP");
        assertThat(entity.getValorUnitario()).isEqualTo(9.80);
        assertThat(entity.getDocumentoRegistro()).isEqualTo("ANVISA-344");
        assertThat(entity.isControleEspecial()).isTrue();
        assertThat(entity.isExigeReceituario()).isTrue();
        assertThat(entity.getEstoqueMinimo()).isEqualTo(20);
        assertThat(entity.getEstoqueMaximo()).isEqualTo(150);
        assertThat(entity.isAtivo()).isTrue();
    }

    @Test
    void deveAtualizarEntidadePreservandoId() {
        Produto entity = new Produto();
        entity.setId(99L);
        entity.setAtivo(true);

        AtualizarProdutoRequest request = new AtualizarProdutoRequest(
                "MED-010",
                "Amoxicilina",
                "Antibiótico",
                "Medicamento",
                "CX",
                45.0,
                "MAPA-1",
                false,
                false,
                10,
                100,
                false
        );

        mapper.updateEntity(request, entity);

        assertThat(entity.getId()).isEqualTo(99L);
        assertThat(entity.isAtivo()).isFalse();
        ProdutoDetalheResponse response = mapper.toDetalheResponse(entity);
        assertThat(response.estoqueMinimo()).isEqualTo(10);
        assertThat(response.estoqueMaximo()).isEqualTo(100);
    }
}
