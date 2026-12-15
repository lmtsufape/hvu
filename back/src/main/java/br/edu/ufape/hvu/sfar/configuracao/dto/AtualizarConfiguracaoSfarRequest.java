package br.edu.ufape.hvu.sfar.configuracao.dto;

import java.time.LocalTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AtualizarConfiguracaoSfarRequest(
        @NotNull(message = "O início do turno da manhã é obrigatório.")
        LocalTime inicioManha,

        @NotNull(message = "O término do turno da manhã é obrigatório.")
        LocalTime fimManha,

        @NotNull(message = "O início do turno da tarde é obrigatório.")
        LocalTime inicioTarde,

        @NotNull(message = "O término do turno da tarde é obrigatório.")
        LocalTime fimTarde,

        @NotNull(message = "O início da janela de montagem de kit é obrigatório.")
        LocalTime janelaKitInicio,

        @NotNull(message = "O término da janela de montagem de kit é obrigatório.")
        LocalTime janelaKitFim,

        @NotNull(message = "O prazo de retirada é obrigatório.")
        @Min(value = 1, message = "O prazo de retirada deve ser de pelo menos 1 dia útil.")
        @Max(value = 30, message = "O prazo de retirada deve ser de no máximo 30 dias úteis.")
        Integer diasUteisRetirada,

        @NotNull(message = "O prazo de prorrogação de retirada é obrigatório.")
        @Min(value = 1, message = "A prorrogação deve ser de pelo menos 1 dia útil.")
        @Max(value = 30, message = "A prorrogação deve ser de no máximo 30 dias úteis.")
        Integer diasUteisProrrogacaoRetirada,

        @NotNull(message = "O prazo de regularização de contingência é obrigatório.")
        @Min(value = 12, message = "O prazo de contingência deve ser de pelo menos 12 horas úteis.")
        @Max(value = 240, message = "O prazo de contingência deve ser de no máximo 240 horas úteis.")
        Integer horasUteisContingencia,

        @NotNull(message = "A antecedência mínima do kit cirúrgico é obrigatória.")
        @Min(value = 1, message = "A antecedência mínima deve ser de pelo menos 1 hora.")
        @Max(value = 168, message = "A antecedência mínima deve ser de no máximo 168 horas.")
        Integer horasAntecedenciaKit,

        @NotNull(message = "O prazo excepcional de devolução de kit é obrigatório.")
        @Min(value = 1, message = "O prazo de devolução deve ser de pelo menos 1 dia útil.")
        @Max(value = 30, message = "O prazo de devolução deve ser de no máximo 30 dias úteis.")
        Integer diasUteisDevolucaoKit,

        @NotNull(message = "A janela de alerta de vencimento é obrigatória.")
        @Min(value = 7, message = "A janela de alerta deve ser de pelo menos 7 dias.")
        @Max(value = 365, message = "A janela de alerta deve ser de no máximo 365 dias.")
        Integer diasAlertaVencimento,

        @NotNull(message = "O período para item ocioso é obrigatório.")
        @Min(value = 15, message = "O período de ociosidade deve ser de pelo menos 15 dias.")
        @Max(value = 730, message = "O período de ociosidade deve ser de no máximo 730 dias.")
        Integer diasItemOcioso
) {
}
