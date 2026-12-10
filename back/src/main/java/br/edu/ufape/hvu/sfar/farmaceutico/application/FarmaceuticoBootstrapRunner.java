package br.edu.ufape.hvu.sfar.farmaceutico.application;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;
import lombok.RequiredArgsConstructor;

/**
 * Provisiona de forma idempotente o primeiro farmacêutico em ambientes sem seed (ex.: produção)
 * exclusivamente quando as variáveis de ambiente `SFAR_BOOTSTRAP_FARMACEUTICO_*` estiverem definidas
 * e ainda não existir nenhum registro na tabela `farmaceutico`.
 */
@Component
@Order(50)
@RequiredArgsConstructor
public class FarmaceuticoBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FarmaceuticoBootstrapRunner.class);

    private final FarmaceuticoBootstrapProperties properties;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final KeycloakFarmaciaPort keycloakFarmaciaPort;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.estaConfigurado()) {
            return;
        }

        if (farmaceuticoRepository.count() > 0) {
            log.info("Bootstrap de farmacêutico SFAR ignorado: já existe farmacêutico cadastrado.");
            return;
        }

        String email = FarmaceuticoMapper.normalizarEmail(properties.getEmail());
        String cpf = properties.getCpf().trim();
        String crf = FarmaceuticoMapper.normalizarCrf(properties.getCrf());
        String nome = properties.getNome().trim();
        String telefone = properties.getTelefone() == null ? null : properties.getTelefone().trim();

        Optional<String> userIdExistente = keycloakFarmaciaPort.buscarUserIdPorIdentificador(email)
                .or(() -> keycloakFarmaciaPort.buscarUserIdPorIdentificador(cpf));

        boolean criadoNoKeycloakAgora = false;
        String userId;
        if (userIdExistente.isPresent()) {
            userId = userIdExistente.get();
        } else {
            userId = keycloakFarmaciaPort.criarUsuarioFarmaceutico(cpf, email, properties.getSenha());
            criadoNoKeycloakAgora = true;
        }

        try {
            Farmaceutico farmaceutico = new Farmaceutico();
            farmaceutico.setNome(nome);
            farmaceutico.setEmail(email);
            farmaceutico.setCpf(cpf);
            farmaceutico.setTelefone(telefone != null && telefone.isEmpty() ? null : telefone);
            farmaceutico.setCrf(crf);
            farmaceutico.setUserId(userId);
            farmaceutico.setDeleted(false);

            farmaceuticoRepository.save(farmaceutico);
            log.info("Primeiro farmacêutico SFAR provisionado com sucesso (CRF: {}).", crf);
        } catch (RuntimeException ex) {
            if (criadoNoKeycloakAgora) {
                try {
                    keycloakFarmaciaPort.excluirUsuario(userId);
                } catch (RuntimeException ignored) {
                    // Preserva a causa raiz da falha local
                }
            }
            throw ex;
        }
    }
}
