package br.edu.ufape.hvu.sfar.shared.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.sfar.farmaceutico.seed.FarmaceuticoSfarSeeder;
import br.edu.ufape.hvu.sfar.fornecedor.seed.FornecedorSfarSeeder;
import br.edu.ufape.hvu.sfar.produto.seed.ProdutoSfarSeeder;
import lombok.RequiredArgsConstructor;

@Component
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@Order(100)
@RequiredArgsConstructor
public class SfarSeedOrchestrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SfarSeedOrchestrator.class);

    private final FarmaceuticoSfarSeeder farmaceuticoSfarSeeder;
    private final FornecedorSfarSeeder fornecedorSfarSeeder;
    private final ProdutoSfarSeeder produtoSfarSeeder;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Iniciando seeders determinísticos do módulo SFAR...");
        farmaceuticoSfarSeeder.seed();
        fornecedorSfarSeeder.seed();
        produtoSfarSeeder.seed();
        log.info("Seeders do módulo SFAR concluídos.");
    }
}
