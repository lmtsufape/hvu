package br.edu.ufape.hvu.sfar.solicitacao.domain;

public enum DestinacaoItem {
    BAIXA_USO,
    RETORNO_ESTOQUE,
    DESCARTE_AVARIA,
    DESCARTE_VALIDADE,
    EXTRAVIO_PERDA;

    public boolean exigeJustificativa() {
        return this == DESCARTE_AVARIA || this == DESCARTE_VALIDADE || this == EXTRAVIO_PERDA;
    }

    public boolean representaDescarteOuPerda() {
        return this == DESCARTE_AVARIA || this == DESCARTE_VALIDADE || this == EXTRAVIO_PERDA;
    }
}
