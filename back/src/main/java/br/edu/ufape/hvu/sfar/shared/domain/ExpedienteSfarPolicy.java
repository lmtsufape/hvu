package br.edu.ufape.hvu.sfar.shared.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Política de expediente e calendário útil da Farmácia Hospitalar (SFAR):
 * segunda a sexta-feira, das 07h30 às 12h00 e das 13h00 às 16h30,
 * excluindo fins de semana, feriados nacionais brasileiros e feriados configurados.
 */
@Component
public class ExpedienteSfarPolicy {

    public static final LocalTime INICIO_MANHA = LocalTime.of(7, 30);
    public static final LocalTime FIM_MANHA = LocalTime.of(12, 0);
    public static final LocalTime INICIO_TARDE = LocalTime.of(13, 0);
    public static final LocalTime FIM_TARDE = LocalTime.of(16, 30);

    public static final LocalTime JANELA_KIT_INICIO = LocalTime.of(8, 30);
    public static final LocalTime JANELA_KIT_FIM = LocalTime.of(15, 0);

    private static final Set<MonthDay> FERIADOS_FIXOS_BR = Set.of(
            MonthDay.of(1, 1),   // Confraternização Universal
            MonthDay.of(4, 21),  // Tiradentes
            MonthDay.of(5, 1),   // Dia do Trabalho
            MonthDay.of(9, 7),   // Independência do Brasil
            MonthDay.of(10, 12), // Nossa Senhora Aparecida
            MonthDay.of(11, 2),  // Finados
            MonthDay.of(11, 15), // Proclamação da República
            MonthDay.of(11, 20), // Dia Nacional de Zumbi e da Consciência Negra
            MonthDay.of(12, 25)  // Natal
    );

    private final Set<LocalDate> feriadosExtras;

    public ExpedienteSfarPolicy() {
        this("");
    }

    @Autowired
    public ExpedienteSfarPolicy(
            @Value("${sfar.calendario.feriados:}") String feriadosConfigurados) {
        this.feriadosExtras = parseFeriados(feriadosConfigurados);
    }

    public ExpedienteSfarPolicy(Set<LocalDate> feriadosExtras) {
        this.feriadosExtras = feriadosExtras == null
                ? Collections.emptySet()
                : Set.copyOf(feriadosExtras);
    }

    public boolean isFeriado(LocalDate data) {
        if (FERIADOS_FIXOS_BR.contains(MonthDay.from(data))) {
            return true;
        }
        if (feriadosExtras.contains(data)) {
            return true;
        }
        LocalDate pascoa = calcularDomingoPascoa(data.getYear());
        return data.equals(pascoa.minusDays(48)) // Segunda de Carnaval
                || data.equals(pascoa.minusDays(47)) // Terça de Carnaval
                || data.equals(pascoa.minusDays(2))  // Sexta-feira Santa
                || data.equals(pascoa.plusDays(60)); // Corpus Christi
    }

    public boolean isDiaUtil(LocalDate data) {
        DayOfWeek diaSemana = data.getDayOfWeek();
        if (diaSemana == DayOfWeek.SATURDAY || diaSemana == DayOfWeek.SUNDAY) {
            return false;
        }
        return !isFeriado(data);
    }

    public boolean estaNoExpediente(LocalDateTime dataHora) {
        if (!isDiaUtil(dataHora.toLocalDate())) {
            return false;
        }
        LocalTime hora = dataHora.toLocalTime();
        boolean turnoManha = !hora.isBefore(INICIO_MANHA) && !hora.isAfter(FIM_MANHA);
        boolean turnoTarde = !hora.isBefore(INICIO_TARDE) && !hora.isAfter(FIM_TARDE);
        return turnoManha || turnoTarde;
    }

    public boolean estaNaJanelaMontagemKit(LocalDateTime dataHora) {
        if (!estaNoExpediente(dataHora)) {
            return false;
        }
        LocalTime hora = dataHora.toLocalTime();
        return !hora.isBefore(JANELA_KIT_INICIO) && !hora.isAfter(JANELA_KIT_FIM);
    }

    public LocalDate proximoDiaUtil(LocalDate data) {
        LocalDate cursor = data.plusDays(1);
        while (!isDiaUtil(cursor)) {
            cursor = cursor.plusDays(1);
        }
        return cursor;
    }

    public LocalDateTime proximoInicioExpediente(LocalDateTime dataHora) {
        if (estaNoExpediente(dataHora)) {
            return dataHora;
        }
        LocalDate data = dataHora.toLocalDate();
        LocalTime hora = dataHora.toLocalTime();

        if (isDiaUtil(data)) {
            if (hora.isBefore(INICIO_MANHA)) {
                return LocalDateTime.of(data, INICIO_MANHA);
            }
            if (hora.isAfter(FIM_MANHA) && hora.isBefore(INICIO_TARDE)) {
                return LocalDateTime.of(data, INICIO_TARDE);
            }
        }
        return LocalDateTime.of(proximoDiaUtil(data), INICIO_MANHA);
    }

    /**
     * Algoritmo de Meeus/Jones/Butcher para o Domingo de Páscoa no calendário gregoriano.
     */
    static LocalDate calcularDomingoPascoa(int ano) {
        int a = ano % 19;
        int b = ano / 100;
        int c = ano % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int mes = (h + l - 7 * m + 114) / 31;
        int dia = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(ano, mes, dia);
    }

    private Set<LocalDate> parseFeriados(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptySet();
        }
        Set<LocalDate> result = new HashSet<>();
        for (String token : raw.split(",")) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty()) {
                try {
                    result.add(LocalDate.parse(trimmed));
                } catch (DateTimeParseException ignored) {
                    // Ignora entradas malformadas na configuração opcional
                }
            }
        }
        return Set.copyOf(result);
    }
}
