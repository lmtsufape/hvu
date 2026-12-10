package br.edu.ufape.hvu.sfar.fornecedor;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.sfar.fornecedor.application.FornecedorMapper;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AtualizarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.CriarFornecedorRequest;

class FornecedorMapperTest {

    private final FornecedorMapper mapper = new FornecedorMapper();

    @Test
    void deveConverterCriarRequestNormalizandoCnpjEOpcionais() {
        CriarFornecedorRequest request = new CriarFornecedorRequest(
                "  FarmaVet Ltda  ",
                "  FarmaVet  ",
                "11.222.333/0001-81",
                "   ",
                "  vendas@farmavet.com  ",
                null
        );

        Fornecedor entity = mapper.toEntity(request);

        assertThat(entity.getNome()).isEqualTo("FarmaVet Ltda");
        assertThat(entity.getNomeFantasia()).isEqualTo("FarmaVet");
        assertThat(entity.getCnpj()).isEqualTo("11222333000181");
        assertThat(entity.getContato()).isNull();
        assertThat(entity.getEmail()).isEqualTo("vendas@farmavet.com");
        assertThat(entity.isAtivo()).isTrue();
    }

    @Test
    void deveAtualizarFornecedorPreservandoId() {
        Fornecedor entity = new Fornecedor();
        entity.setId(33L);
        entity.setAtivo(true);

        AtualizarFornecedorRequest request = new AtualizarFornecedorRequest(
                "Nova Razão Social",
                null,
                "04.252.011/0001-10",
                "(87) 3761-0000",
                null,
                false
        );

        mapper.updateEntity(request, entity);

        assertThat(entity.getId()).isEqualTo(33L);
        assertThat(entity.getCnpj()).isEqualTo("04252011000110");
        assertThat(entity.isAtivo()).isFalse();
    }
}
