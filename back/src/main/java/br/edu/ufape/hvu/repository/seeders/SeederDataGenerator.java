package br.edu.ufape.hvu.repository.seeders;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import com.github.javafaker.Faker;

public final class SeederDataGenerator {

    private static final String[] BAIRROS_PADRAO = {
            "Heliópolis", "Boa Vista", "Severiano Moraes Filho", "São José",
            "Aloísio Pinto", "Magano", "Centro", "Indiano", "Cohab I", "Cohab II"
    };

    private SeederDataGenerator() {
    }

    public static Faker novoFakerPtBr() {
        return new Faker(Locale.forLanguageTag("pt-BR"));
    }

    public static String gerarCpfValido() {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int[] n = new int[11];
        while (true) {
            boolean todosIguais = true;
            for (int i = 0; i < 9; i++) {
                n[i] = rng.nextInt(10);
                if (i > 0 && n[i] != n[0]) {
                    todosIguais = false;
                }
            }
            if (!todosIguais) {
                break;
            }
        }
        int soma1 = 0;
        for (int i = 0; i < 9; i++) {
            soma1 += n[i] * (10 - i);
        }
        int resto1 = (soma1 * 10) % 11;
        n[9] = resto1 == 10 ? 0 : resto1;

        int soma2 = 0;
        for (int i = 0; i < 10; i++) {
            soma2 += n[i] * (11 - i);
        }
        int resto2 = (soma2 * 10) % 11;
        n[10] = resto2 == 10 ? 0 : resto2;

        return String.format(
                "%d%d%d.%d%d%d.%d%d%d-%d%d",
                n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7], n[8], n[9], n[10]);
    }

    public static String gerarCelularPtBr() {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        int parte1 = rng.nextInt(1000, 10000);
        int parte2 = rng.nextInt(1000, 10000);
        return String.format("(87) 9%04d-%04d", parte1, parte2);
    }

    public static String gerarCepValido() {
        int numero = ThreadLocalRandom.current().nextInt(55290000, 55299999);
        String cep = String.valueOf(numero);
        return cep.substring(0, 5) + "-" + cep.substring(5);
    }

    public static String gerarCrmvValido() {
        int numero = ThreadLocalRandom.current().nextInt(10000, 99999);
        return "CRMV-PE " + numero;
    }

    public static String gerarRgValido() {
        int numero = ThreadLocalRandom.current().nextInt(1000000, 9999999);
        return String.valueOf(numero);
    }

    public static String gerarBairro() {
        return BAIRROS_PADRAO[ThreadLocalRandom.current().nextInt(BAIRROS_PADRAO.length)];
    }
}
