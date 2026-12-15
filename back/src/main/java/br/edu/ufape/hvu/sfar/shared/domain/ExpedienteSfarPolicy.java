package br.edu.ufape.hvu.sfar.shared.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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
    private SfarParametrosProvider parametrosProvider = SfarParametrosProvider.padrao();

    public ExpedienteSfarPolicy() {
        this("");
    }

    @Autowired
    public ExpedienteSfarPolicy(
            @Value("${sfar.calendario.feriados:}") String feriadosConfigurados,
            @Autowired(required = false) SfarParametrosProvider parametrosProvider) {
        this.feriadosExtras = parseFeriados(feriadosConfigurados);
        if (parametrosProvider != null) {
            this.parametrosProvider = parametrosProvider;
        }
    }

    public ExpedienteSfarPolicy(String feriadosConfigurados) {
        this.feriadosExtras = parseFeriados(feriadosConfigurados);
    }

    public ExpedienteSfarPolicy(Set<LocalDate> feriadosExtras) {
        this.feriadosExtras = feriadosExtras == null
                ? Collections.emptySet()
                : Set.copyOf(feriadosExtras);
    }

    public ExpedienteSfarPolicy(Set<LocalDate> feriadosExtras, SfarParametrosProvider parametrosProvider) {
        this.feriadosExtras = feriadosExtras == null
                ? Collections.emptySet()
                : Set.copyOf(feriadosExtras);
        if (parametrosProvider != null) {
            this.parametrosProvider = parametrosProvider;
        }
    }

    public SfarParametrosSnapshot obterParametros() {
        return parametrosProvider != null ? parametrosProvider.obterParametros() : SfarParametrosSnapshot.padrao();
    }

    public boolean isFeriado(LocalDate data) {
        if (FERIADOS_FIXOS_BR.contains(MonthDay.from(data))) {
            return true;
        }
        if (feriadosExtras.contains(data)) {
            return true;
        }
        if (parametrosProvider != null && parametrosProvider.isFeriadoLocal(data)) {
            return true;
        }
        LocalDate pascoa = calcularDomingoPascoa(data.getYear());
        return data.equals(pascoa.minusDays(48)) // Segunda de Carnaval
                || data.equals(pascoa.minusDays(47)) // Terça de Carnaval
                || data.equals(pascoa.minusDays(2))  // Sexta-feira Santa
                || data.equals(pascoa.plusDays(60)); // Corpus Christi
    }

    public static List<FeriadoNacionalInfo> listarFeriadosNacionais(int ano) {
        LocalDate pascoa = calcularDomingoPascoa(ano);
        return List.of(
                new FeriadoNacionalInfo(LocalDate.of(ano, 1, 1), "Confraternização Universal", true),
                new FeriadoNacionalInfo(pascoa.minusDays(48), "Carnaval (Segunda-feira)", false),
                new FeriadoNacionalInfo(pascoa.minusDays(47), "Carnaval (Terça-feira)", false),
                new FeriadoNacionalInfo(pascoa.minusDays(2), "Sexta-feira Santa", false),
                new FeriadoNacionalInfo(LocalDate.of(ano, 4, 21), "Tiradentes", true),
                new FeriadoNacionalInfo(LocalDate.of(ano, 5, 1), "Dia do Trabalho", true),
                new FeriadoNacionalInfo(pascoa.plusDays(60), "Corpus Christi", false),
                new FeriadoNacionalInfo(LocalDate.of(ano, 9, 7), "Independência do Brasil", true),
                new FeriadoNacionalInfo(LocalDate.of(ano, 10, 12), "Nossa Senhora Aparecida", true),
                new FeriadoNacionalInfo(LocalDate.of(ano, 11, 2), "Finados", true),
                new FeriadoNacionalInfo(LocalDate.of(ano, 11, 15), "Proclamação da República", true),
                new FeriadoNacionalInfo(LocalDate.of(ano, 11, 20), "Dia Nacional de Zumbi e da Consciência Negra", true),
                new FeriadoNacionalInfo(LocalDate.of(ano, 12, 25), "Natal", true)
        );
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
        SfarParametrosSnapshot p = obterParametros();
        LocalTime hora = dataHora.toLocalTime();
        boolean turnoManha = !hora.isBefore(p.inicioManha()) && !hora.isAfter(p.fimManha());
        boolean turnoTarde = !hora.isBefore(p.inicioTarde()) && !hora.isAfter(p.fimTarde());
        return turnoManha || turnoTarde;
    }

    public boolean estaNaJanelaMontagemKit(LocalDateTime dataHora) {
        if (!estaNoExpediente(dataHora)) {
            return false;
        }
        SfarParametrosSnapshot p = obterParametros();
        LocalTime hora = dataHora.toLocalTime();
        return !hora.isBefore(p.janelaKitInicio()) && !hora.isAfter(p.janelaKitFim());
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
        SfarParametrosSnapshot p = obterParametros();
        LocalDate data = dataHora.toLocalDate();
        LocalTime hora = dataHora.toLocalTime();

        if (isDiaUtil(data)) {
            if (hora.isBefore(p.inicioManha())) {
                return LocalDateTime.of(data, p.inicioManha());
            }
            if (hora.isAfter(p.fimManha()) && hora.isBefore(p.inicioTarde())) {
                return LocalDateTime.of(data, p.inicioTarde());
            }
        }
        return LocalDateTime.of(proximoDiaUtil(data), p.inicioManha());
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
