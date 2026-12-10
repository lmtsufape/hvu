package br.edu.ufape.hvu.sfar.estoque.domain;

public enum TipoBaixaEspecial {
    DESCARTE(TipoMovimentacao.SAIDA_DESCARTE),
    DOACAO(TipoMovimentacao.SAIDA_DOACAO),
    PERMUTA(TipoMovimentacao.SAIDA_PERMUTA);

    private final TipoMovimentacao tipoMovimentacao;

    TipoBaixaEspecial(TipoMovimentacao tipoMovimentacao) {
        this.tipoMovimentacao = tipoMovimentacao;
    }

    public TipoMovimentacao toTipoMovimentacao() {
        return tipoMovimentacao;
    }
}
