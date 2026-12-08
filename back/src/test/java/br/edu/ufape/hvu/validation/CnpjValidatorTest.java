package br.edu.ufape.hvu.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CnpjValidatorTest {

    private final CnpjValidator validator = new CnpjValidator();

    @Test
    void deveAceitarCnpjsValidosComESemMascara() {
        assertThat(CnpjValidator.isCnpjValido("11222333000181")).isTrue();
        assertThat(CnpjValidator.isCnpjValido("11.222.333/0001-81")).isTrue();
        assertThat(CnpjValidator.isCnpjValido("04.252.011/0001-10")).isTrue();
        assertThat(CnpjValidator.isCnpjValido("27.865.757/0001-02")).isTrue();
        assertThat(validator.isValid("45.997.418/0001-53", null)).isTrue();
    }

    @Test
    void deveRejeitarCnpjsInvalidos() {
        assertThat(CnpjValidator.isCnpjValido("11222333000180")).isFalse(); // DV errado
        assertThat(CnpjValidator.isCnpjValido("11222333000191")).isFalse(); // DV errado
        assertThat(CnpjValidator.isCnpjValido("00000000000000")).isFalse(); // repetidos
        assertThat(CnpjValidator.isCnpjValido("11.111.111/1111-11")).isFalse(); // repetidos
        assertThat(CnpjValidator.isCnpjValido("123456789")).isFalse(); // tamanho inválido
        assertThat(CnpjValidator.isCnpjValido("abcdefghijklmn")).isFalse();
        assertThat(validator.isValid("11.222.333/0001-99", null)).isFalse();
    }

    @Test
    void deveNormalizarCnpjMantendoApenasDigitos() {
        assertThat(CnpjValidator.normalizarCnpj("11.222.333/0001-81")).isEqualTo("11222333000181");
        assertThat(CnpjValidator.normalizarCnpj(null)).isNull();
    }
}
