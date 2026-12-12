package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.util.List;

public record RestricoesMedicoResponse(
        boolean suspensoContingencia,
        List<String> protocolosContingenciaAtrasados,
        boolean suspensoKitCirurgico,
        List<String> protocolosKitAtrasados
) {
}
