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
        Produto produto = criarProduto(1L, "PROD-001", "Dipirona", true);
        when(produtoRepository.save(produto)).thenReturn(produto);

        Produto resultado = produtoService.saveProduto(produto);

        assertThat(resultado).isEqualTo(produto);
        verify(produtoRepository).save(produto);
    }

    @Test
    void deveRetornarProdutoQuandoExistir() {
        Produto produto = criarProduto(1L, "PROD-001", "Dipirona", true);
        when(produtoRepository.findById(1L)).thenReturn(Optional.of(produto));

        Produto resultado = produtoService.findProdutoById(1L);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getCodigo()).isEqualTo("PROD-001");
        assertThat(resultado.isAtivo()).isTrue();
        verify(produtoRepository).findById(1L);
    }

    @Test
    void deveLancarIdNotFoundExceptionQuandoNaoExistir() {
        when(produtoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.findProdutoById(99L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveListarTodosOsProdutosOrdenados() {
        List<Produto> produtos = List.of(
                criarProduto(1L, "PROD-001", "Dipirona", true),
                criarProduto(2L, "PROD-002", "Seringa 5ml", false)
        );
        when(produtoRepository.findAllByOrderByNomeAscIdAsc()).thenReturn(produtos);

        List<Produto> resultado = produtoService.getAllProduto();

        assertThat(resultado).hasSize(2);
        verify(produtoRepository).findAllByOrderByNomeAscIdAsc();
    }

    @Test
    void devePesquisarProdutosConformeFiltrosInformados() {
        Produto ativo = criarProduto(1L, "PROD-001", "Dipirona", true);
        Produto inativo = criarProduto(2L, "PROD-002", "Seringa", false);

        when(produtoRepository.findAllByOrderByNomeAscIdAsc()).thenReturn(List.of(ativo, inativo));
        when(produtoRepository.findByAtivoOrderByNomeAscIdAsc(false)).thenReturn(List.of(inativo));
        when(produtoRepository.pesquisarPorTermo("%dip%")).thenReturn(List.of(ativo));
        when(produtoRepository.pesquisarPorTermoEAtivo("%dip%", true)).thenReturn(List.of(ativo));

        assertThat(produtoService.pesquisarProdutos("   ", null)).hasSize(2);
        assertThat(produtoService.pesquisarProdutos(null, false)).containsExactly(inativo);
        assertThat(produtoService.pesquisarProdutos("  DIP  ", null)).containsExactly(ativo);
        assertThat(produtoService.pesquisarProdutos("Dip", true)).containsExactly(ativo);

        verify(produtoRepository).findAllByOrderByNomeAscIdAsc();
        verify(produtoRepository).findByAtivoOrderByNomeAscIdAsc(false);
        verify(produtoRepository).pesquisarPorTermo("%dip%");
        verify(produtoRepository).pesquisarPorTermoEAtivo("%dip%", true);
    }

    @Test
    void deveDeletarProdutoQuandoExistir() {
        Produto produto = criarProduto(1L, "PROD-001", "Dipirona", true);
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

    private Produto criarProduto(long id, String codigo, String nome, boolean ativo) {
        return new Produto(
                id,
                codigo,
                nome,
                "Descrição padrão",
                "Medicamento",
                "UN",
                12.5,
                "REG-123",
                ativo
        );
    }
}
