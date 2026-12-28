package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import br.edu.ufape.hvu.sfar.solicitacao.domain.StatusSolicitacao;

public record SolicitacaoDevolvivelResponse(
        long id,
        String numeroProtocolo,
        CategoriaSolicitacao categoria,
        StatusSolicitacao status,
        LocalDateTime dataCriacao,
        LocalDateTime dataProcedimento,
        LocalDateTime dataLimiteDevolucaoKit,
        String setor,
        String animalNome,
        String animalProntuario,
        List<ItemDispensadoDevolucaoResponse> itensDispensados
) {
    public record ItemDispensadoDevolucaoResponse(
            long itemSolicitacaoId,
            long produtoId,
            String produtoCodigo,
            String produtoNome,
            String unidadeMedida,
            boolean controleEspecial,
            boolean exigeReceituario,
            long loteId,
            String numeroLote,
            LocalDate dataValidade,
            BigDecimal quantidadeDispensada,
            boolean fracionavel,
            String unidadeConteudo
    ) {
    }
}
