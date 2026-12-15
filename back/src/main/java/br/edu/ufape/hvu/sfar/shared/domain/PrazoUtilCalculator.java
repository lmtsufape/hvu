package br.edu.ufape.hvu.sfar.shared.domain;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

/**
 * Calculadora de prazos operacionais da SFAR baseada em dias úteis e janelas de expediente.
 */
@Component
@RequiredArgsConstructor
public class PrazoUtilCalculator {

    public static final int DIAS_UTEIS_RETIRADA = 4;
    public static final int DIAS_UTEIS_PRORROGACAO_RETIRADA = 4;
    public static final int HORAS_UTEIS_CONTINGENCIA = 48;
    public static final int DIAS_UTEIS_DEVOLUCAO_EXCEPCIONAL_KIT = 3;
    public static final int HORAS_ANTECEDENCIA_KIT = 24;

    private final ExpedienteSfarPolicy expedientePolicy;

    public LocalDateTime adicionarDiasUteis(LocalDateTime referencia, int diasUteis) {
        if (diasUteis < 0) {
            throw new IllegalArgumentException("Quantidade de dias úteis não pode ser negativa.");
        }
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        LocalDate data = referencia.toLocalDate();
        int restantes = diasUteis;
        while (restantes > 0) {
            data = expedientePolicy.proximoDiaUtil(data);
            restantes--;
        }
        LocalTime horario = referencia.toLocalTime();
        if (horario.isAfter(p.fimTarde())) {
            horario = p.fimTarde();
        }
        return LocalDateTime.of(data, horario);
    }

    public LocalDateTime calcularPrazoRetirada(LocalDateTime dataDisponibilizacao) {
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        LocalDate dataLimite = dataDisponibilizacao.toLocalDate();
        int restantes = p.diasUteisRetirada();
        while (restantes > 0) {
            dataLimite = expedientePolicy.proximoDiaUtil(dataLimite);
            restantes--;
        }
        return LocalDateTime.of(dataLimite, p.fimTarde());
    }

    public LocalDateTime prorrogarPrazoRetirada(LocalDateTime limiteAtual, LocalDateTime referenciaAgora) {
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        LocalDateTime base = (limiteAtual != null && limiteAtual.isAfter(referenciaAgora))
                ? limiteAtual
                : referenciaAgora;
        LocalDate dataLimite = base.toLocalDate();
        int restantes = p.diasUteisProrrogacaoRetirada();
        while (restantes > 0) {
            dataLimite = expedientePolicy.proximoDiaUtil(dataLimite);
            restantes--;
        }
        return LocalDateTime.of(dataLimite, p.fimTarde());
    }

    public LocalDateTime calcularPrazoRegularizacaoContingencia(LocalDateTime abertura) {
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        return adicionarHorasUteis(abertura, p.horasUteisContingencia());
    }

    public LocalDateTime calcularPrazoDevolucaoExcepcionalKit(LocalDateTime referenciaBase) {
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        return adicionarDiasUteis(referenciaBase, p.diasUteisDevolucaoKit())
                .toLocalDate()
                .atTime(p.fimTarde());
    }

    /**
     * Calcula +N horas úteis contando apenas dias úteis (cada dia útil = 24h úteis corridas).
     * Para 48h úteis, equivale a 2 dias úteis a partir do início útil da referência.
     */
    public LocalDateTime adicionarHorasUteis(LocalDateTime referencia, int horasUteis) {
        if (horasUteis < 0) {
            throw new IllegalArgumentException("Quantidade de horas úteis não pode ser negativa.");
        }
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        LocalDateTime cursor = expedientePolicy.isDiaUtil(referencia.toLocalDate())
                ? referencia
                : LocalDateTime.of(expedientePolicy.proximoDiaUtil(referencia.toLocalDate()), p.inicioManha());

        int diasInteiros = horasUteis / 24;
        int horasRestantes = horasUteis % 24;

        LocalDate data = cursor.toLocalDate();
        for (int i = 0; i < diasInteiros; i++) {
            data = expedientePolicy.proximoDiaUtil(data);
        }
        LocalDateTime resultado = LocalDateTime.of(data, cursor.toLocalTime()).plusHours(horasRestantes);
        if (!expedientePolicy.isDiaUtil(resultado.toLocalDate())) {
            resultado = LocalDateTime.of(expedientePolicy.proximoDiaUtil(resultado.toLocalDate()), resultado.toLocalTime());
        }
        return resultado;
    }

    public LocalDateTime calcularPrazoMontagemKit(LocalDateTime dataAbertura) {
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        if (expedientePolicy.estaNaJanelaMontagemKit(dataAbertura)) {
            return adicionarHorasUteis(dataAbertura, 24);
        }
        LocalDate proximoUtil = expedientePolicy.isDiaUtil(dataAbertura.toLocalDate())
                && dataAbertura.toLocalTime().isBefore(p.janelaKitInicio())
                ? dataAbertura.toLocalDate()
                : expedientePolicy.proximoDiaUtil(dataAbertura.toLocalDate());
        LocalDateTime inicioJanela = LocalDateTime.of(proximoUtil, p.janelaKitInicio());
        return adicionarHorasUteis(inicioJanela, 24);
    }

    public boolean possuiAntecedenciaMinimaKit(LocalDateTime dataAbertura, LocalDateTime dataProcedimento) {
        if (dataAbertura == null || dataProcedimento == null) {
            return false;
        }
        SfarParametrosSnapshot p = expedientePolicy.obterParametros();
        return Duration.between(dataAbertura, dataProcedimento).toHours() >= p.horasAntecedenciaKit();
    }
}
