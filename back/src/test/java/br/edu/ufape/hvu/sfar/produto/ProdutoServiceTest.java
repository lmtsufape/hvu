package br.edu.ufape.hvu.sfar.produto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.sfar.produto.application.ProdutoMapper;
import br.edu.ufape.hvu.sfar.produto.application.ProdutoService;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.produto.dto.CriarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoDetalheResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository repository;

    private ProdutoService service;

    @BeforeEach
    void setUp() {
        service = new ProdutoService(repository, new ProdutoMapper());
    }

    @Test
    void deveCriarProdutoValido() {
        CriarProdutoRequest request = new CriarProdutoRequest(
                "MED-001", "Dipirona", "Analgésico", "Medicamento", "FR",
                12.50, "MAPA-1", false, false, 10, 80, true
        );
        when(repository.existsByCodigo("MED-001")).thenReturn(false);
        when(repository.save(any(Produto.class))).thenAnswer(inv -> {
            Produto p = inv.getArgument(0);
            p.setId(5L);
            return p;
        });

        ProdutoDetalheResponse saved = service.criar(request);

        assertThat(saved.id()).isEqualTo(5L);
        assertThat(saved.codigo()).isEqualTo("MED-001");
        assertThat(saved.estoqueMinimo()).isEqualTo(10);
        assertThat(saved.estoqueMaximo()).isEqualTo(80);
    }

    @Test
    void deveRejeitarCodigoDuplicado() {
        CriarProdutoRequest request = new CriarProdutoRequest(
                "MED-001", "Dipirona", null, "Medicamento", "FR",
                12.50, null, false, false, 0, null, true
        );
        when(repository.existsByCodigo("MED-001")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(request))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("código");
    }

    @Test
    void deveRejeitarEstoqueMaximoMenorQueMinimo() {
        CriarProdutoRequest request = new CriarProdutoRequest(
                "MED-002", "Tramadol", null, "Medicamento", "AMP",
                10.0, null, true, true, 50, 10, true
        );
        when(repository.existsByCodigo("MED-002")).thenReturn(false);

        assertThatThrownBy(() -> service.criar(request))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("Estoque máximo");
    }

    @Test
    void deveAlterarStatusELancarNotFoundQuandoInexistente() {
        Produto existente = new Produto();
        existente.setId(7L);
        existente.setAtivo(true);
        when(repository.findById(7L)).thenReturn(Optional.of(existente));
        when(repository.save(existente)).thenReturn(existente);

        ProdutoDetalheResponse res = service.alterarStatus(7L, false);
        assertThat(res.ativo()).isFalse();
        verify(repository).save(existente);

        when(repository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.buscarPorId(999L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveRejeitarExclusaoDeProdutoComVinculosRetornandoErroAmigavel() {
        Produto existente = new Produto();
        existente.setId(8L);
        existente.setCodigo("MED-VINC");
        when(repository.findById(8L)).thenReturn(Optional.of(existente));
        when(repository.possuiVinculos(8L)).thenReturn(true);

        assertThatThrownBy(() -> service.excluir(8L))
                .isInstanceOf(SfarDomainException.class)
                .hasMessageContaining("Inative-o no catálogo");
    }
}
