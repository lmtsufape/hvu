package br.edu.ufape.hvu.sfar.shared.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.seed.FarmaceuticoSfarSeeder;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.fornecedor.seed.FornecedorSfarSeeder;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.produto.seed.ProdutoSfarSeeder;

@ExtendWith(MockitoExtension.class)
class SfarSeedOrchestratorTest {

    @Mock
    private FarmaceuticoRepository farmaceuticoRepository;

    @Mock
    private FornecedorRepository fornecedorRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Test
    void deveExecutarSeedersEmOrdemESerIdempotenteEmReexecucao() {
        Set<String> crfsSalvos = new HashSet<>();
        when(farmaceuticoRepository.findByUserId(anyString())).thenReturn(Optional.empty());
        when(farmaceuticoRepository.existsByCrf(anyString())).thenAnswer(inv -> crfsSalvos.contains(inv.getArgument(0)));
        when(farmaceuticoRepository.save(any(Farmaceutico.class))).thenAnswer(inv -> {
            Farmaceutico f = inv.getArgument(0);
            crfsSalvos.add(f.getCrf());
            return f;
        });

        Set<String> cnpjsSalvos = new HashSet<>();
        when(fornecedorRepository.existsByCnpj(anyString())).thenAnswer(inv -> cnpjsSalvos.contains(inv.getArgument(0)));
        when(fornecedorRepository.save(any(Fornecedor.class))).thenAnswer(inv -> {
            Fornecedor f = inv.getArgument(0);
            cnpjsSalvos.add(f.getCnpj());
            return f;
        });

        Set<String> codigosSalvos = new HashSet<>();
        when(produtoRepository.existsByCodigo(anyString())).thenAnswer(inv -> codigosSalvos.contains(inv.getArgument(0)));
        when(produtoRepository.save(any(Produto.class))).thenAnswer(inv -> {
            Produto p = inv.getArgument(0);
            codigosSalvos.add(p.getCodigo());
            return p;
        });

        SfarSeedOrchestrator orchestrator = new SfarSeedOrchestrator(List.of(
                new FarmaceuticoSfarSeeder(farmaceuticoRepository),
                new FornecedorSfarSeeder(fornecedorRepository),
                new ProdutoSfarSeeder(produtoRepository)
        ));

        DefaultApplicationArguments args = new DefaultApplicationArguments();
        orchestrator.run(args);
        orchestrator.run(args);

        assertThat(crfsSalvos).hasSize(1);
        assertThat(cnpjsSalvos).hasSize(3);
        assertThat(codigosSalvos).hasSize(6);

        verify(farmaceuticoRepository, times(1)).save(any(Farmaceutico.class));
        verify(fornecedorRepository, times(3)).save(any(Fornecedor.class));
        verify(produtoRepository, times(6)).save(any(Produto.class));
    }
}
