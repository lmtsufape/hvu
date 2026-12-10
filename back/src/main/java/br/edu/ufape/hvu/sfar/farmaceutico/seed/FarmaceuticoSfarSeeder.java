package br.edu.ufape.hvu.sfar.farmaceutico.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.shared.seed.SfarSeeder;
import lombok.RequiredArgsConstructor;

@Component
@Order(10)
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class FarmaceuticoSfarSeeder implements SfarSeeder {

    private static final Logger log = LoggerFactory.getLogger(FarmaceuticoSfarSeeder.class);

    public static final String DEV_KEYCLOAK_USER_ID = "a7f3c8e2-4b1d-4e9a-8c2f-9d1e5b3a7f01";
    public static final String DEV_CRF = "CRF-PE 12345";

    private final FarmaceuticoRepository farmaceuticoRepository;

    @Override
    public String nome() {
        return "farmaceutico";
    }

    @Override
    @Transactional
    public void seed() {
        if (farmaceuticoRepository.findByUserId(DEV_KEYCLOAK_USER_ID).isPresent()
                || farmaceuticoRepository.existsByCrf(DEV_CRF)) {
            return;
        }

        Farmaceutico dev = new Farmaceutico();
        dev.setNome("Farmacêutico HVU (Dev)");
        dev.setEmail("farmaceutico@farmaceutico.com");
        dev.setCpf("123.456.789-01");
        dev.setTelefone("(87) 99999-0001");
        dev.setCrf(DEV_CRF);
        dev.setUserId(DEV_KEYCLOAK_USER_ID);
        dev.setDeleted(false);

        farmaceuticoRepository.save(dev);
        log.info("Seeder SFAR: farmacêutico dev criado ({}).", DEV_CRF);
    }
}
