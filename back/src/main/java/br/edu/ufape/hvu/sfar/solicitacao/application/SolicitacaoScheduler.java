package br.edu.ufape.hvu.sfar.solicitacao.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

@Component
@ConditionalOnProperty(name = "sfar.scheduler.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class SolicitacaoScheduler {

    private static final Logger log = LoggerFactory.getLogger(SolicitacaoScheduler.class);

    private final SolicitacaoService solicitacaoService;

    @Scheduled(
            cron = "${sfar.scheduler.retiradas-vencidas-cron:0 15 6 * * *}",
            zone = "${sfar.scheduler.zone:America/Recife}"
    )
    public void executarRotinaDiariaRetiradasVencidas() {
        int canceladas = solicitacaoService.processarVencidasNaoRetiradas();
        int kitsAtrasados = solicitacaoService.processarAlertasKitsAtrasados();
        int contingenciasVencidas = solicitacaoService.processarAlertasContingenciasVencidas();
        log.debug(
                "Rotina agendada SFAR (solicitações) finalizada. Canceladas: {}, Kits atrasados alertados: {}, Contingências vencidas alertadas: {}",
                canceladas, kitsAtrasados, contingenciasVencidas);
    }
}
