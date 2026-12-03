package br.edu.ufape.hvu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.controller.dto.request.ProdutoRequest;
import br.edu.ufape.hvu.controller.dto.response.ProdutoResponse;
import br.edu.ufape.hvu.model.Produto;

class ProdutoMapperTest {

    private final ProdutoMapper mapper = new ProdutoMapper();

    @Test
    void deveConverterRequestParaEntidadeNormalizandoCampos() {
        ProdutoRequest request = new ProdutoRequest();
        request.setCodigo("  PROD-001  ");
        request.setNome("  Soro Fisiológico  ");
        request.setDescricao("   ");
        request.setCategoria("  Insumo ");
        request.setUnidadeMedida("  ML ");
        request.setValorUnitario(8.75);
        request.setDocumentoRegistro("  ANVISA-99  ");

        Produto entity = mapper.toEntity(request);

        assertThat(entity.getId()).isZero();
        assertThat(entity.getCodigo()).isEqualTo("PROD-001");
        assertThat(entity.getNome()).isEqualTo("Soro Fisiológico");
        assertThat(entity.getDescricao()).isNull();
        assertThat(entity.getCategoria()).isEqualTo("Insumo");
        assertThat(entity.getUnidadeMedida()).isEqualTo("ML");
        assertThat(entity.getValorUnitario()).isEqualTo(8.75);
        assertThat(entity.getDocumentoRegistro()).isEqualTo("ANVISA-99");
    }

    @Test
    void deveAtualizarEntidadeSemAlterarId() {
        Produto existente = new Produto(
                42L,
                "PROD-001",
                "Nome Antigo",
                "Desc Antiga",
                "Cat Antiga",
                "UN",
                10.0,
                "DOC-1"
        );

        ProdutoRequest request = new ProdutoRequest();
        request.setCodigo("PROD-002");
        request.setNome("Nome Novo");
        request.setDescricao("Desc Nova");
        request.setCategoria("Cat Nova");
        request.setUnidadeMedida("CX");
        request.setValorUnitario(25.5);
        request.setDocumentoRegistro(null);

        mapper.updateEntity(request, existente);

        assertThat(existente.getId()).isEqualTo(42L);
        assertThat(existente.getCodigo()).isEqualTo("PROD-002");
        assertThat(existente.getNome()).isEqualTo("Nome Novo");
        assertThat(existente.getDescricao()).isEqualTo("Desc Nova");
        assertThat(existente.getCategoria()).isEqualTo("Cat Nova");
        assertThat(existente.getUnidadeMedida()).isEqualTo("CX");
        assertThat(existente.getValorUnitario()).isEqualTo(25.5);
        assertThat(existente.getDocumentoRegistro()).isNull();
    }

    @Test
    void deveConverterEntidadeEListaParaResponse() {
        Produto produto = new Produto(
                7L,
                "PROD-007",
                "Luva Estéril",
                "Caixa com 50 pares",
                "Descartável",
                "CX",
                49.9,
                "MS-007"
        );

        ProdutoResponse response = mapper.toResponse(produto);
        List<ProdutoResponse> lista = mapper.toResponseList(List.of(produto));

        assertThat(response.getId()).isEqualTo(7L);
        assertThat(response.getCodigo()).isEqualTo("PROD-007");
        assertThat(response.getNome()).isEqualTo("Luva Estéril");
        assertThat(response.getDescricao()).isEqualTo("Caixa com 50 pares");
        assertThat(response.getCategoria()).isEqualTo("Descartável");
        assertThat(response.getUnidadeMedida()).isEqualTo("CX");
        assertThat(response.getValorUnitario()).isEqualTo(49.9);
        assertThat(response.getDocumentoRegistro()).isEqualTo("MS-007");
        assertThat(lista).hasSize(1);
    }
}
