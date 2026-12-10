package br.edu.ufape.hvu.sfar.shared.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CnpjValidator implements ConstraintValidator<CnpjValido, String> {

    private static final int[] PESOS_PRIMEIRO_DIGITO = { 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2 };
    private static final int[] PESOS_SEGUNDO_DIGITO = { 6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2 };

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.trim().isEmpty()) {
            return true; // @NotBlank trata obrigatoriedade
        }
        return isCnpjValido(value);
    }

    public static String normalizarCnpj(String cnpj) {
        if (cnpj == null) {
            return null;
        }
        return cnpj.replaceAll("\\D", "");
    }

    public static boolean isCnpjValido(String cnpj) {
        String digitos = normalizarCnpj(cnpj);
        if (digitos == null || digitos.length() != 14) {
            return false;
        }

        if (digitos.chars().distinct().count() == 1) {
            return false;
        }

        int primeiroDigito = calcularDigito(digitos, PESOS_PRIMEIRO_DIGITO);
        if (primeiroDigito != Character.getNumericValue(digitos.charAt(12))) {
            return false;
        }

        int segundoDigito = calcularDigito(digitos, PESOS_SEGUNDO_DIGITO);
        return segundoDigito == Character.getNumericValue(digitos.charAt(13));
    }

    private static int calcularDigito(String digitos, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += Character.getNumericValue(digitos.charAt(i)) * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
