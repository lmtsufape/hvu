package br.edu.ufape.hvu.repository.seeders;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.sfar.shared.validation.SfarValidationUtils;

class SeederDataGeneratorTest {

    private static final Pattern CPF_PATTERN = Pattern.compile("^\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}$");
    private static final Pattern TELEFONE_PATTERN = Pattern.compile("^\\(\\d{2}\\) 9\\d{4}-\\d{4}$");
    private static final Pattern CEP_PATTERN = Pattern.compile("^\\d{5}-\\d{3}$");

    @Test
    void deveGerarCpfsValidosModulo11EFormatados() {
        for (int i = 0; i < 50; i++) {
            String cpf = SeederDataGenerator.gerarCpfValido();
            assertThat(cpf).matches(CPF_PATTERN);
            assertThat(isCpfValidoModulo11(cpf)).as("CPF válido: %s", cpf).isTrue();
        }
    }

    @Test
    void deveGerarTelefonesCelularesCepsECrmvsValidos() {
        for (int i = 0; i < 20; i++) {
            String tel = SeederDataGenerator.gerarCelularPtBr();
            assertThat(tel).matches(TELEFONE_PATTERN);
            SfarValidationUtils.validarTelefoneOpcional(tel);

            String cep = SeederDataGenerator.gerarCepValido();
            assertThat(cep).matches(CEP_PATTERN);

            String crmv = SeederDataGenerator.gerarCrmvValido();
            assertThat(crmv).startsWith("CRMV-PE ");
        }
    }

    private boolean isCpfValidoModulo11(String cpfFormatado) {
        String d = cpfFormatado.replaceAll("\\D", "");
        if (d.length() != 11 || d.chars().distinct().count() == 1) {
            return false;
        }
        int soma1 = 0;
        for (int i = 0; i < 9; i++) {
            soma1 += (d.charAt(i) - '0') * (10 - i);
        }
        int r1 = soma1 % 11;
        int dv1 = r1 < 2 ? 0 : 11 - r1;
        if (dv1 != (d.charAt(9) - '0')) {
            return false;
        }
        int soma2 = 0;
        for (int i = 0; i < 10; i++) {
            soma2 += (d.charAt(i) - '0') * (11 - i);
        }
        int r2 = soma2 % 11;
        int dv2 = r2 < 2 ? 0 : 11 - r2;
        return dv2 == (d.charAt(10) - '0');
    }
}
