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
import br.edu.ufape.hvu.model.Fornecedor;
import br.edu.ufape.hvu.repository.FornecedorRepository;

@ExtendWith(MockitoExtension.class)
class FornecedorServiceTest {

    @Mock
    private FornecedorRepository fornecedorRepository;

    @InjectMocks
    private FornecedorService fornecedorService;

    @Test
    void deveSalvarFornecedor() {
        Fornecedor fornecedor = criarFornecedor(1L, "VetDistribuidora", "11222333000181", true);
        when(fornecedorRepository.save(fornecedor)).thenReturn(fornecedor);

        Fornecedor resultado = fornecedorService.saveFornecedor(fornecedor);

        assertThat(resultado).isEqualTo(fornecedor);
        verify(fornecedorRepository).save(fornecedor);
    }

    @Test
    void deveRetornarFornecedorQuandoExistir() {
        Fornecedor fornecedor = criarFornecedor(1L, "VetDistribuidora", "11222333000181", true);
        when(fornecedorRepository.findById(1L)).thenReturn(Optional.of(fornecedor));

        Fornecedor resultado = fornecedorService.findFornecedorById(1L);

        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getCnpj()).isEqualTo("11222333000181");
        verify(fornecedorRepository).findById(1L);
    }

    @Test
    void deveLancarIdNotFoundExceptionQuandoNaoExistir() {
        when(fornecedorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fornecedorService.findFornecedorById(99L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveListarTodosOsFornecedoresOrdenados() {
        List<Fornecedor> lista = List.of(
                criarFornecedor(1L, "Alfa Vet", "11222333000181", true),
                criarFornecedor(2L, "Beta Farma", "04252011000110", false)
        );
        when(fornecedorRepository.findAllByOrderByNomeAscIdAsc()).thenReturn(lista);

        assertThat(fornecedorService.getAllFornecedor()).hasSize(2);
        verify(fornecedorRepository).findAllByOrderByNomeAscIdAsc();
    }

    @Test
    void devePesquisarFornecedoresConformeFiltrosInformados() {
        Fornecedor ativo = criarFornecedor(1L, "Alfa Vet", "11222333000181", true);
        Fornecedor inativo = criarFornecedor(2L, "Beta Farma", "04252011000110", false);

        when(fornecedorRepository.findAllByOrderByNomeAscIdAsc()).thenReturn(List.of(ativo, inativo));
        when(fornecedorRepository.findByAtivoOrderByNomeAscIdAsc(false)).thenReturn(List.of(inativo));
        when(fornecedorRepository.pesquisarPorTermo("%alfa%", false, "")).thenReturn(List.of(ativo));
        when(fornecedorRepository.pesquisarPorTermoEAtivo("%11.222%", true, "%11222%", true))
                .thenReturn(List.of(ativo));

        assertThat(fornecedorService.pesquisarFornecedores("  ", null)).hasSize(2);
        assertThat(fornecedorService.pesquisarFornecedores(null, false)).containsExactly(inativo);
        assertThat(fornecedorService.pesquisarFornecedores("  Alfa  ", null)).containsExactly(ativo);
        assertThat(fornecedorService.pesquisarFornecedores("11.222", true)).containsExactly(ativo);

        verify(fornecedorRepository).findAllByOrderByNomeAscIdAsc();
        verify(fornecedorRepository).findByAtivoOrderByNomeAscIdAsc(false);
        verify(fornecedorRepository).pesquisarPorTermo("%alfa%", false, "");
        verify(fornecedorRepository).pesquisarPorTermoEAtivo("%11.222%", true, "%11222%", true);
    }

    @Test
    void deveDeletarFornecedorQuandoExistir() {
        Fornecedor fornecedor = criarFornecedor(1L, "Alfa Vet", "11222333000181", true);
        when(fornecedorRepository.findById(1L)).thenReturn(Optional.of(fornecedor));

        fornecedorService.deleteFornecedor(1L);

        verify(fornecedorRepository).delete(fornecedor);
    }

    @Test
    void deveLancarIdNotFoundExceptionAoDeletarInexistente() {
        when(fornecedorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fornecedorService.deleteFornecedor(99L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveVerificarExistenciaPorCnpj() {
        when(fornecedorRepository.existsByCnpj("11222333000181")).thenReturn(true);
        when(fornecedorRepository.existsByCnpjAndIdNot("11222333000181", 2L)).thenReturn(true);

        assertThat(fornecedorService.existsByCnpj("11222333000181")).isTrue();
        assertThat(fornecedorService.existsByCnpjAndIdNot("11222333000181", 2L)).isTrue();
    }

    private Fornecedor criarFornecedor(long id, String nome, String cnpj, boolean ativo) {
        return new Fornecedor(id, nome, cnpj, "(87) 99999-0000", "contato@vet.com", ativo);
    }
}
