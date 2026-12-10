package br.edu.ufape.hvu.sfar.shared.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CnpjValidatorTest {

    @Test
    void deveValidarCnpjsValidosComESemMascara() {
        assertThat(CnpjValidator.isCnpjValido("11.222.333/0001-81")).isTrue();
        assertThat(CnpjValidator.isCnpjValido("11222333000181")).isTrue();
        assertThat(CnpjValidator.isCnpjValido("04.252.011/0001-10")).isTrue();
        assertThat(CnpjValidator.isCnpjValido("27.865.757/0001-02")).isTrue();
    }

    @Test
    void deveRejeitarCnpjsInvalidosOuComDigitosRepetidos() {
        assertThat(CnpjValidator.isCnpjValido(null)).isFalse();
        assertThat(CnpjValidator.isCnpjValido("")).isFalse();
        assertThat(CnpjValidator.isCnpjValido("123456")).isFalse();
        assertThat(CnpjValidator.isCnpjValido("11.111.111/1111-11")).isFalse();
        assertThat(CnpjValidator.isCnpjValido("11.222.333/0001-99")).isFalse();
    }

    @Test
    void deveNormalizarCnpjRemovendoCaracteresNaoNumericos() {
        assertThat(CnpjValidator.normalizarCnpj("11.222.333/0001-81")).isEqualTo("11222333000181");
        assertThat(CnpjValidator.normalizarCnpj(null)).isNull();
    }
}
