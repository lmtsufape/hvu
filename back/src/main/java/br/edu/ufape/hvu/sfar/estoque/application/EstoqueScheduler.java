package br.edu.ufape.hvu.sfar.estoque.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

@Component
@ConditionalOnProperty(name = "sfar.scheduler.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class EstoqueScheduler {

    private static final Logger log = LoggerFactory.getLogger(EstoqueScheduler.class);

    private final EstoqueService estoqueService;

    @Scheduled(
            cron = "${sfar.scheduler.lotes-vencidos-cron:0 0 6 * * *}",
            zone = "${sfar.scheduler.zone:America/Recife}"
    )
    public void executarRotinaDiariaLotesVencidos() {
        int atualizados = estoqueService.marcarLotesVencidos();
        int alertadosValidade = estoqueService.gerarAlertasLotesVencendo();
        int alertadosEstoqueBaixo = estoqueService.gerarAlertasEstoqueBaixo();
        log.debug(
                "Rotina agendada SFAR (estoque) finalizada. Vencidos: {}, alertas validade: {}, alertas estoque baixo: {}",
                atualizados, alertadosValidade, alertadosEstoqueBaixo);
    }
}
