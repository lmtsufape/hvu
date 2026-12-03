package br.edu.ufape.hvu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.model.Produto;
import br.edu.ufape.hvu.repository.ProdutoRepository;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private ProdutoService produtoService;

    @Test
    void deveSalvarProduto() {
        Produto produto = criarProduto(1L, "PROD-001", "Dipirona");
        when(produtoRepository.save(produto)).thenReturn(produto);

        Produto resultado = produtoService.saveProduto(produto);

        assertThat(resultado).isEqualTo(produto);
        verify(produtoRepository).save(produto);
    }

    @Test
    void deveRetornarProdutoQuandoExistir() {
        Produto produto = criarProduto(1L, "PROD-001", "Dipirona");
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));

        Produto resultado = produtoService.findProdutoById(1L);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getCodigo()).isEqualTo("PROD-001");
        verify(produtoRepository).findById(1L);
    }

    @Test
    void deveLancarIdNotFoundExceptionQuandoNaoExistir() {
        when(produtoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.findProdutoById(99L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveListarTodosOsProdutos() {
        List<Produto> produtos = List.of(
                criarProduto(1L, "PROD-001", "Dipirona"),
                criarProduto(2L, "PROD-002", "Seringa 5ml")
        );
        when(produtoRepository.findAll()).thenReturn(produtos);

        List<Produto> resultado = produtoService.getAllProduto();

        assertThat(resultado).hasSize(2);
        verify(produtoRepository).findAll();
    }

    @Test
    void deveDeletarProdutoQuandoExistir() {
        Produto produto = criarProduto(1L, "PROD-001", "Dipirona");
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));

        produtoService.deleteProduto(1L);

        verify(produtoRepository).delete(produto);
    }

    @Test
    void deveLancarIdNotFoundExceptionAoDeletarInexistente() {
        when(produtoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.deleteProduto(99L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveVerificarExistenciaPorCodigo() {
        when(produtoRepository.existsByCodigo("PROD-001")).thenReturn(true);
        when(produtoRepository.existsByCodigoAndIdNot("PROD-001", 2L)).thenReturn(true);

        assertThat(produtoService.existsByCodigo("PROD-001")).isTrue();
        assertThat(produtoService.existsByCodigoAndIdNot("PROD-001", 2L)).isTrue();
    }

    private Produto criarProduto(long id, String codigo, String nome) {
        return new Produto(
                id,
                codigo,
                nome,
                "Descrição padrão",
                "Medicamento",
                "UN",
                12.5,
                "REG-123"
        );
    }
}
