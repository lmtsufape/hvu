package br.edu.ufape.hvu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.controller.dto.request.FornecedorRequest;
import br.edu.ufape.hvu.controller.dto.response.FornecedorResponse;
import br.edu.ufape.hvu.model.Fornecedor;

class FornecedorMapperTest {

    private final FornecedorMapper mapper = new FornecedorMapper();

    @Test
    void deveConverterRequestParaEntidadeNormalizandoCnpjECampos() {
        FornecedorRequest request = new FornecedorRequest();
        request.setNome("  Distribuidora Vet  ");
        request.setCnpj("11.222.333/0001-81");
        request.setContato("   ");
        request.setEmail("  contato@vet.com.br  ");

        Fornecedor entity = mapper.toEntity(request);

        assertThat(entity.getId()).isZero();
        assertThat(entity.getNome()).isEqualTo("Distribuidora Vet");
        assertThat(entity.getCnpj()).isEqualTo("11222333000181");
        assertThat(entity.getContato()).isNull();
        assertThat(entity.getEmail()).isEqualTo("contato@vet.com.br");
        assertThat(entity.isAtivo()).isTrue();
    }

    @Test
    void deveRespeitarAtivoFalseNaCriacao() {
        FornecedorRequest request = new FornecedorRequest();
        request.setNome("Fornecedor Inativo");
        request.setCnpj("04252011000110");
        request.setAtivo(false);

        Fornecedor entity = mapper.toEntity(request);

        assertThat(entity.isAtivo()).isFalse();
    }

    @Test
    void deveAtualizarEntidadeSemAlterarIdEPreservandoAtivoQuandoNulo() {
        Fornecedor existente = new Fornecedor(
                15L,
                "Nome Antigo",
                "11222333000181",
                "Antigo",
                "antigo@vet.com",
                false
        );

        FornecedorRequest request = new FornecedorRequest();
        request.setNome("Nome Novo");
        request.setCnpj("04.252.011/0001-10");
        request.setContato("(87) 3764-5500");
        request.setEmail(null);

        mapper.updateEntity(request, existente);

        assertThat(existente.getId()).isEqualTo(15L);
        assertThat(existente.getNome()).isEqualTo("Nome Novo");
        assertThat(existente.getCnpj()).isEqualTo("04252011000110");
        assertThat(existente.getContato()).isEqualTo("(87) 3764-5500");
        assertThat(existente.getEmail()).isNull();
        assertThat(existente.isAtivo()).isFalse();

        request.setAtivo(true);
        mapper.updateEntity(request, existente);
        assertThat(existente.isAtivo()).isTrue();
    }

    @Test
    void deveConverterEntidadeEListaParaResponse() {
        Fornecedor fornecedor = new Fornecedor(
                3L,
                "FarmaVet",
                "27865757000102",
                "(81) 98888-7777",
                "vendas@farmavet.com",
                false
        );

        FornecedorResponse response = mapper.toResponse(fornecedor);
        List<FornecedorResponse> lista = mapper.toResponseList(List.of(fornecedor));

        assertThat(response.getId()).isEqualTo(3L);
        assertThat(response.getNome()).isEqualTo("FarmaVet");
        assertThat(response.getCnpj()).isEqualTo("27865757000102");
        assertThat(response.getContato()).isEqualTo("(81) 98888-7777");
        assertThat(response.getEmail()).isEqualTo("vendas@farmavet.com");
        assertThat(response.isAtivo()).isFalse();
        assertThat(lista).hasSize(1);
    }
}
