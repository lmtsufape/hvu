package br.edu.ufape.hvu.sfar.shared.domain;

import java.time.LocalDate;

public interface SfarParametrosProvider {

    SfarParametrosSnapshot obterParametros();

    boolean isFeriadoLocal(LocalDate data);

    static SfarParametrosProvider padrao() {
        return new SfarParametrosProvider() {
            @Override
            public SfarParametrosSnapshot obterParametros() {
                return SfarParametrosSnapshot.padrao();
            }

            @Override
            public boolean isFeriadoLocal(LocalDate data) {
                return false;
            }
        };
    }
}
