package br.edu.ufape.hvu.sfar.configuracao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.sfar.configuracao.domain.ConfiguracaoSfar;
import br.edu.ufape.hvu.sfar.configuracao.domain.FeriadoSfar;
import br.edu.ufape.hvu.sfar.shared.domain.ExpedienteSfarPolicy;
import br.edu.ufape.hvu.sfar.shared.domain.PrazoUtilCalculator;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosProvider;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosSnapshot;

class ConfiguracaoSfarDomainTest {

    @Test
    void deveValidarInvariantesDeHorarioEPrazosEmConfiguracaoSfar() {
        ConfiguracaoSfar cfg = ConfiguracaoSfar.criarPadrao();
        assertThat(cfg.getDiasUteisRetirada()).isEqualTo(4);
        assertThat(cfg.getDiasAlertaVencimento()).isEqualTo(60);

        // Janela de kit fora do expediente -> erro
        assertThatThrownBy(() -> cfg.atualizar(
                LocalTime.of(8, 0), LocalTime.of(12, 0),
                LocalTime.of(13, 0), LocalTime.of(17, 0),
                LocalTime.of(7, 30), LocalTime.of(15, 0),
                4, 4, 48, 24, 3, 60, 90, null))
                .isInstanceOf(SfarDomainException.class);

        // Turno da manhã invertido -> erro
        assertThatThrownBy(() -> cfg.atualizar(
                LocalTime.of(12, 0), LocalTime.of(8, 0),
                LocalTime.of(13, 0), LocalTime.of(17, 0),
                LocalTime.of(9, 0), LocalTime.of(15, 0),
                4, 4, 48, 24, 3, 60, 90, null))
                .isInstanceOf(SfarDomainException.class);

        // Atualização válida e restauração de padrões
        cfg.atualizar(
                LocalTime.of(8, 0), LocalTime.of(12, 0),
                LocalTime.of(13, 30), LocalTime.of(17, 30),
                LocalTime.of(9, 0), LocalTime.of(16, 0),
                5, 3, 72, 12, 4, 45, 120, null);
        assertThat(cfg.getDiasUteisRetirada()).isEqualTo(5);
        assertThat(cfg.getDiasAlertaVencimento()).isEqualTo(45);

        cfg.aplicarPadroes(null);
        assertThat(cfg.getDiasUteisRetirada()).isEqualTo(4);
        assertThat(cfg.getInicioManha()).isEqualTo(LocalTime.of(7, 30));
    }

    @Test
    void deveReconhecerFeriadoPontualERecorrenteAnual() {
        FeriadoSfar pontual = FeriadoSfar.criar(LocalDate.of(2026, 7, 10), "Recesso UFAPE", false, null);
        assertThat(pontual.correspondeAData(LocalDate.of(2026, 7, 10))).isTrue();
        assertThat(pontual.correspondeAData(LocalDate.of(2027, 7, 10))).isFalse();

        FeriadoSfar recorrente = FeriadoSfar.criar(LocalDate.of(2026, 6, 24), "São João", true, null);
        assertThat(recorrente.correspondeAData(LocalDate.of(2026, 6, 24))).isTrue();
        assertThat(recorrente.correspondeAData(LocalDate.of(2028, 6, 24))).isTrue();
        assertThat(recorrente.correspondeAData(LocalDate.of(2026, 6, 25))).isFalse();
    }

    @Test
    void expedienteEPrazoCalculatorDevemRespeitarParametrosEFeriadosDinamicos() {
        SfarParametrosSnapshot custom = new SfarParametrosSnapshot(
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                LocalTime.of(13, 0),
                LocalTime.of(17, 0),
                LocalTime.of(9, 0),
                LocalTime.of(15, 0),
                2,
                3,
                24,
                12,
                5,
                30,
                60
        );
        SfarParametrosProvider provider = new SfarParametrosProvider() {
            @Override
            public SfarParametrosSnapshot obterParametros() {
                return custom;
            }

            @Override
            public boolean isFeriadoLocal(LocalDate data) {
                return data.equals(LocalDate.of(2026, 8, 11)); // terça-feira feriado local
            }
        };

        ExpedienteSfarPolicy policy = new ExpedienteSfarPolicy(Set.of(), provider);
        PrazoUtilCalculator calculator = new PrazoUtilCalculator(policy);

        // 07:45 fora do expediente (início customizado 08:00)
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 8, 10, 7, 45))).isFalse();
        assertThat(policy.estaNoExpediente(LocalDateTime.of(2026, 8, 10, 16, 45))).isTrue();

        // Retirada a partir de segunda 10/08 com +2 dias úteis pulando terça 11/08 (feriado local) -> quinta 13/08 17:00
        LocalDateTime prazoRetirada = calculator.calcularPrazoRetirada(LocalDateTime.of(2026, 8, 10, 10, 0));
        assertThat(prazoRetirada).isEqualTo(LocalDateTime.of(2026, 8, 13, 17, 0));

        // Antecedência de kit customizada 12h
        assertThat(calculator.possuiAntecedenciaMinimaKit(
                LocalDateTime.of(2026, 8, 10, 8, 0),
                LocalDateTime.of(2026, 8, 10, 20, 0))).isTrue();
    }
}
