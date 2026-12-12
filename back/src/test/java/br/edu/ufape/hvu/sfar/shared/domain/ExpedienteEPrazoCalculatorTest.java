package br.edu.ufape.hvu.sfar.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ExpedienteEPrazoCalculatorTest {

    private final ExpedienteSfarPolicy policy = new ExpedienteSfarPolicy(Set.of(LocalDate.of(2026, 6, 24)));
    private final PrazoUtilCalculator calculator = new PrazoUtilCalculator(policy);

    @Test
    void deveReconhecerExpedienteTurnosFinsDeSemanaEFeriadosNacionais() {
        // Quarta-feira 2026-06-10 (dia útil normal)
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 7, 29))).isFalse();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 7, 30))).isTrue();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 12, 0))).isTrue();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 12, 30))).isFalse();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 13, 0))).isTrue();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 16, 30))).isTrue();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 10, 16, 31))).isFalse();

        // Fim de semana (sábado 2026-06-13)
        assertThat(policy.isDiaUtil(LocalDate.of(2026, 6, 13))).isFalse();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 6, 13, 10, 0))).isFalse();

        // Feriado fixo (Tiradentes 2026-04-21), móvel (Sexta-feira Santa 2026-04-03) e extra (São João 2026-06-24)
        assertThat(policy.isFeriado(LocalDate.of(2026, 4, 21))).isTrue();
        assertThat(policy.isFeriado(LocalDate.of(2026, 4, 3))).isTrue();
        assertThat(policy.isFeriado(LocalDate.of(2026, 6, 24))).isTrue();
        assertThat(policy.isDiaUtil(LocalDate.of(2026, 6, 24))).isFalse();
    }

    @Test
    void deveCalcularProximoInicioDeExpedienteCorretamente() {
        // Horário de almoço -> retorna 13:00 do mesmo dia
        assertThat(policy.proximoInicioExpediente(LocalDateTime.of(2026, 6, 10, 12, 15)))
                .isEqualTo(LocalDateTime.of(2026, 6, 10, 13, 0));

        // Após 16:30 de sexta (2026-06-12) -> segunda 07:30 (2026-06-15)
        assertThat(policy.proximoInicioExpediente(LocalDateTime.of(2026, 6, 12, 17, 0)))
                .isEqualTo(LocalDateTime.of(2026, 6, 15, 7, 30));

        // Dentro do expediente -> retorna o próprio horário
        LocalDateTime dentro = LocalDateTime.of(2026, 6, 10, 9, 45);
        assertThat(policy.proximoInicioExpediente(dentro)).isEqualTo(dentro);
    }

    @Test
    void deveCalcularPrazoRetiradaDe4DiasUteisEProrrogacaoMais4DiasUteisPulandoFeriadoEFimDeSemana() {
        // Terça 2026-06-23 10:00 -> +4 dias úteis pulando 24/06 (feriado), 27/06 (sáb), 28/06 (dom):
        // 1=25/06(qui), 2=26/06(sex), 3=29/06(seg), 4=30/06(ter) às 16:30
        LocalDateTime prazo = calculator.calcularPrazoRetirada(LocalDateTime.of(2026, 6, 23, 10, 0));
        assertThat(prazo).isEqualTo(LocalDateTime.of(2026, 6, 30, 16, 30));

        // Prorrogação de +4 dias úteis a partir de 30/06(ter):
        // 1=01/07(qua), 2=02/07(qui), 3=03/07(sex), 4=06/07(seg) às 16:30
        LocalDateTime prorrogado = calculator.prorrogarPrazoRetirada(prazo, LocalDateTime.of(2026, 6, 29, 14, 0));
        assertThat(prorrogado).isEqualTo(LocalDateTime.of(2026, 7, 6, 16, 30));
    }

    @Test
    void deveCalcular48HorasUteisParaContingenciaEJanelaDeKitCirurgico() {
        // Sexta 2026-06-12 10:00 + 48h úteis -> Terça 2026-06-16 10:00
        LocalDateTime limiteContingencia = calculator.adicionarHorasUteis(LocalDateTime.of(2026, 6, 12, 10, 0), 48);
        assertThat(limiteContingencia).isEqualTo(LocalDateTime.of(2026, 6, 16, 10, 0));

        // Kit aberto na janela 08:30–15:00 (segunda 10:00) -> prazo terça 10:00
        assertThat(policy.estaNaJanelaMontagemKit(LocalDateTime.of(2026, 6, 15, 10, 0))).isTrue();
        assertThat(calculator.calcularPrazoMontagemKit(LocalDateTime.of(2026, 6, 15, 10, 0)))
                .isEqualTo(LocalDateTime.of(2026, 6, 16, 10, 0));

        // Kit aberto fora da janela (segunda 16:00) -> janela inicia terça 08:30 -> prazo quarta 08:30
        assertThat(policy.estaNaJanelaMontagemKit(LocalDateTime.of(2026, 6, 15, 16, 0))).isFalse();
        assertThat(calculator.calcularPrazoMontagemKit(LocalDateTime.of(2026, 6, 15, 16, 0)))
                .isEqualTo(LocalDateTime.of(2026, 6, 17, 8, 30));

        // Antecedência mínima de 24h
        assertThat(calculator.possuiAntecedenciaMinimaKit(
                LocalDateTime.of(2026, 6, 15, 10, 0),
                LocalDateTime.of(2026, 6, 16, 10, 0))).isTrue();
        assertThat(calculator.possuiAntecedenciaMinimaKit(
                LocalDateTime.of(2026, 6, 15, 10, 0),
                LocalDateTime.of(2026, 6, 16, 9, 59))).isFalse();

        assertThatThrownBy(() -> calculator.adicionarDiasUteis(LocalDateTime.now(), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
