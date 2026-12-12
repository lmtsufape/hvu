package br.edu.ufape.hvu.sfar.notificacao.seed;

import java.time.LocalDateTime;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.seed.FarmaceuticoSfarSeeder;
import br.edu.ufape.hvu.sfar.notificacao.domain.Notificacao;
import br.edu.ufape.hvu.sfar.notificacao.domain.NotificacaoRepository;
import br.edu.ufape.hvu.sfar.notificacao.domain.TipoReferenciaNotificacao;
import br.edu.ufape.hvu.sfar.shared.seed.SfarSeeder;
import lombok.RequiredArgsConstructor;

@Component
@Order(60)
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class NotificacaoSfarSeeder implements SfarSeeder {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoSfarSeeder.class);

    private final NotificacaoRepository notificacaoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;

    @Override
    public String nome() {
        return "notificacao";
    }

    @Override
    @Transactional
    public void seed() {
        Optional<Farmaceutico> farmaOpt = farmaceuticoRepository.findByUserId(FarmaceuticoSfarSeeder.DEV_KEYCLOAK_USER_ID);
        if (farmaOpt.isEmpty()) {
            return;
        }
        Farmaceutico farma = farmaOpt.get();
        LocalDateTime agora = LocalDateTime.now();

        String titulo1 = "Alerta inicial de validade próxima";
        if (!notificacaoRepository.existsByDestinatarioIdAndTituloIgnoreCase(farma.getId(), titulo1)) {
            notificacaoRepository.save(Notificacao.criar(
                    farma,
                    titulo1,
                    "Existem lotes com vencimento previsto para os próximos 60 dias na Análise de Estoque.",
                    TipoReferenciaNotificacao.LOTE_VENCIMENTO,
                    null,
                    agora.minusHours(4)));
        }

        String titulo2 = "Alerta inicial de estoque mínimo";
        if (!notificacaoRepository.existsByDestinatarioIdAndTituloIgnoreCase(farma.getId(), titulo2)) {
            notificacaoRepository.save(Notificacao.criar(
                    farma,
                    titulo2,
                    "Verifique os itens abaixo do estoque mínimo para programar reposição.",
                    TipoReferenciaNotificacao.ESTOQUE_BAIXO,
                    null,
                    agora.minusHours(2)));
            log.info("Seeder SFAR: notificações iniciais criadas para o farmacêutico dev.");
        }
    }
}
