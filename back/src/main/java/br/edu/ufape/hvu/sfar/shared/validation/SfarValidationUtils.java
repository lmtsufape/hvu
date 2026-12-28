package br.edu.ufape.hvu.sfar.shared.validation;

import java.math.BigDecimal;
import java.util.regex.Pattern;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;

public final class SfarValidationUtils {

    private static final Pattern LETRA_PATTERN = Pattern.compile(".*\\p{L}.*");
    private static final Pattern EMAIL_TLD_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    private static final Pattern CRF_PATTERN = Pattern.compile("^CRF-[A-Z]{2}\\s+\\d{3,8}$");

    private SfarValidationUtils() {
    }

    public static void validarNomeCompleto(String nome) {
        if (nome == null || nome.trim().length() < 3 || !LETRA_PATTERN.matcher(nome.trim()).matches()) {
            throw new SfarDomainException("Informe um nome completo válido (mínimo 3 caracteres com letras).");
        }
    }

    public static void validarEmailComDominio(String email) {
        if (email == null || !EMAIL_TLD_PATTERN.matcher(email.trim()).matches()) {
            throw new SfarDomainException("Informe um endereço de e-mail válido com domínio (ex.: nome@dominio.com).");
        }
    }

    public static void validarTelefoneOpcional(String telefone) {
        if (telefone == null || telefone.isBlank()) {
            return;
        }
        String digits = telefone.replaceAll("\\D", "");
        if (digits.length() != 10 && digits.length() != 11) {
            throw new SfarDomainException("Informe um telefone válido com DDD (10 ou 11 dígitos).");
        }
        if (digits.chars().distinct().count() == 1) {
            throw new SfarDomainException("Informe um número de telefone válido.");
        }
        int ddd = Integer.parseInt(digits.substring(0, 2));
        if (ddd < 11 || ddd > 99) {
            throw new SfarDomainException("Informe um DDD válido para o telefone.");
        }
        if (digits.length() == 11 && digits.charAt(2) != '9') {
            throw new SfarDomainException("Telefones celulares com 11 dígitos devem iniciar com o dígito 9 após o DDD.");
        }
    }

    public static void validarCrf(String crfNormalizado) {
        if (crfNormalizado == null || !CRF_PATTERN.matcher(crfNormalizado.trim().toUpperCase()).matches()) {
            throw new SfarDomainException("Informe o CRF no padrão válido (ex.: CRF-PE 12345).");
        }
    }

    public static void validarQuantidadePorTipoProduto(BigDecimal quantidade, boolean fracionavel, String nomeProduto) {
        if (quantidade == null || quantidade.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SfarDomainException("A quantidade de " + nomeProduto + " deve ser maior que zero.");
        }
        if (!fracionavel && quantidade.stripTrailingZeros().scale() > 0) {
            throw new SfarDomainException(
                    "O produto " + nomeProduto + " não é fracionável e exige quantidade inteira.");
        }
    }
}
