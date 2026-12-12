package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;

public record SolicitacaoResumoResponse(
        long id,
        String numeroProtocolo,
        CategoriaSolicitacao categoria,
        StatusSolicitacao status,
        boolean contingencia,
        boolean foraExpediente,
        boolean alertaReservaPessoal,
        LocalDateTime dataCriacao,
        LocalDateTime dataLimiteRetirada,
        LocalDateTime entregueEm,
        long medicoId,
        String medicoNome,
        String medicoCrmv,
        String setor,
        String animalNome,
        String animalProntuario,
        long quantidadeItens
) {
}
