package br.edu.ufape.hvu.sfar.shared.seed;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

@Component
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@Order(100)
@RequiredArgsConstructor
public class SfarSeedOrchestrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SfarSeedOrchestrator.class);

    private final List<SfarSeeder> seeders;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Iniciando {} seeder(s) determinísticos do módulo SFAR...", seeders.size());
        for (SfarSeeder seeder : seeders) {
            log.debug("Executando seeder SFAR: {}", seeder.nome());
            seeder.seed();
        }
        log.info("Seeders do módulo SFAR concluídos.");
    }
}
