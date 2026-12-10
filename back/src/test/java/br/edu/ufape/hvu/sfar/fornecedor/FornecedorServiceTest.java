package br.edu.ufape.hvu.sfar.fornecedor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.sfar.fornecedor.application.FornecedorMapper;
import br.edu.ufape.hvu.sfar.fornecedor.application.FornecedorService;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.fornecedor.dto.CriarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorDetalheResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

@ExtendWith(MockitoExtension.class)
class FornecedorServiceTest {

    @Mock
    private FornecedorRepository repository;

    private FornecedorService service;

    @BeforeEach
    void setUp() {
        service = new FornecedorService(repository, new FornecedorMapper());
    }

    @Test
    void deveCriarFornecedorComCnpjNormalizado() {
        CriarFornecedorRequest request = new CriarFornecedorRequest(
                "FarmaVet Ltda", "FarmaVet", "11.222.333/0001-81",
                "(87) 99999-1111", "contato@farmavet.com", true
        );
        when(repository.existsByCnpj("11222333000181")).thenReturn(false);
        when(repository.save(any(Fornecedor.class))).thenAnswer(inv -> {
            Fornecedor f = inv.getArgument(0);
            f.setId(8L);
            return f;
        });

        FornecedorDetalheResponse res = service.criar(request);

        assertThat(res.id()).isEqualTo(8L);
        assertThat(res.cnpj()).isEqualTo("11222333000181");
    }

    @Test
    void deveRejeitarCnpjDuplicadoEInvalido() {
        CriarFornecedorRequest duplicado = new CriarFornecedorRequest(
                "FarmaVet", null, "11.222.333/0001-81", null, null, true
        );
        when(repository.existsByCnpj("11222333000181")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(duplicado))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("CNPJ");

        CriarFornecedorRequest invalido = new CriarFornecedorRequest(
                "FarmaVet", null, "11.111.111/1111-11", null, null, true
        );
        assertThatThrownBy(() -> service.criar(invalido))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("inválido");
    }

    @Test
    void deveLancarNotFoundParaFornecedorInexistente() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId(404L))
                .isInstanceOf(IdNotFoundException.class);
    }
}
