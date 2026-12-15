package br.edu.ufape.hvu.sfar.configuracao.application;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import br.edu.ufape.hvu.sfar.configuracao.dto.ExecucaoRotinasResponse;
import br.edu.ufape.hvu.sfar.estoque.application.EstoqueService;
import br.edu.ufape.hvu.sfar.solicitacao.application.SolicitacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RotinasSfarService {

    private final EstoqueService estoqueService;
    private final SolicitacaoService solicitacaoService;

    public ExecucaoRotinasResponse executarTodas() {
        int lotesMarcadosVencidos = estoqueService.marcarLotesVencidos();
        int alertasValidadeGerados = estoqueService.gerarAlertasLotesVencendo();
        int alertasEstoqueBaixoGerados = estoqueService.gerarAlertasEstoqueBaixo();
        int solicitacoesExpiradas = solicitacaoService.processarVencidasNaoRetiradas();
        int kitsAtrasadosNotificados = solicitacaoService.processarAlertasKitsAtrasados();
        int contingenciasVencidasNotificadas = solicitacaoService.processarAlertasContingenciasVencidas();

        return new ExecucaoRotinasResponse(
                lotesMarcadosVencidos,
                alertasValidadeGerados,
                alertasEstoqueBaixoGerados,
                solicitacoesExpiradas,
                kitsAtrasadosNotificados,
                contingenciasVencidasNotificadas,
                LocalDateTime.now()
        );
    }
}
