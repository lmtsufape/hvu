package br.edu.ufape.hvu.sfar.solicitacao.domain;

public enum StatusSolicitacao {
    ABERTA,
    EM_ANALISE,
    DISPONIVEL_PARA_RETIRADA,
    ATENDIDA_PARCIALMENTE,
    AGUARDANDO_DEVOLUCAO_KIT,
    CONFERENCIA_KIT,
    CONCLUIDA,
    CANCELADA,
    VENCIDA_NAO_RETIRADA;

    public boolean isTerminal() {
        return this == CONCLUIDA || this == CANCELADA || this == VENCIDA_NAO_RETIRADA;
    }

    public boolean isAguardandoRetirada() {
        return this == DISPONIVEL_PARA_RETIRADA || this == ATENDIDA_PARCIALMENTE;
    }

    public boolean isCancelavelPeloMedico() {
        return this == ABERTA || this == EM_ANALISE;
    }

    public boolean isAnalisavelOuDispensavel() {
        return this == ABERTA || this == EM_ANALISE || this == ATENDIDA_PARCIALMENTE;
    }
}
