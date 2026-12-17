package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Dados opcionais de um paciente avulso (não cadastrado no HVU) vinculados a uma solicitação SFAR.
 * Todos os campos são opcionais.
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record PacienteAvulsoDados(
        @Size(max = 160, message = "Nome do paciente deve ter no máximo 160 caracteres.")
        String nome,

        @Size(max = 60, message = "Número do prontuário deve ter no máximo 60 caracteres.")
        String codigoProntuario,

        @Size(max = 80, message = "Espécie deve ter no máximo 80 caracteres.")
        String especie,

        @Size(max = 80, message = "Raça deve ter no máximo 80 caracteres.")
        String raca,

        @PositiveOrZero(message = "Peso do paciente deve ser maior ou igual a zero.")
        Double peso,

        @Size(max = 30, message = "Sexo deve ter no máximo 30 caracteres.")
        String sexo,

        LocalDate dataNascimento,

        @Size(max = 30, message = "Tipo do animal deve ter no máximo 30 caracteres.")
        String tipo,

        @Size(max = 300, message = "Alergias devem ter no máximo 300 caracteres.")
        String alergias,

        @Size(max = 500, message = "Observações do paciente devem ter no máximo 500 caracteres.")
        String observacoes
) {
    public boolean isVazio() {
        return isBlank(nome)
                && isBlank(codigoProntuario)
                && isBlank(especie)
                && isBlank(raca)
                && peso == null
                && isBlank(sexo)
                && dataNascimento == null
                && isBlank(tipo)
                && isBlank(alergias)
                && isBlank(observacoes);
    }

    public PacienteAvulsoDados normalizado() {
        return new PacienteAvulsoDados(
                trim(nome),
                trim(codigoProntuario),
                trim(especie),
                trim(raca),
                peso,
                trim(sexo),
                dataNascimento,
                trim(tipo),
                trim(alergias),
                trim(observacoes)
        );
    }

    public String gerarResumoTexto() {
        if (isVazio()) {
            return null;
        }
        List<String> partes = new ArrayList<>();
        if (!isBlank(nome)) {
            partes.add(nome.trim());
        }
        if (!isBlank(especie) || !isBlank(raca)) {
            String er = (!isBlank(especie) ? especie.trim() : "")
                    + (!isBlank(especie) && !isBlank(raca) ? " / " : "")
                    + (!isBlank(raca) ? raca.trim() : "");
            partes.add(er);
        }
        if (peso != null) {
            partes.add(String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f kg", peso)
                    .replace(",00 kg", " kg"));
        }
        if (!isBlank(codigoProntuario)) {
            partes.add("Pront. " + codigoProntuario.trim());
        }
        if (partes.isEmpty() && !isBlank(observacoes)) {
            partes.add(observacoes.trim());
        }
        String resumo = String.join(" — ", partes);
        return resumo.length() > 180 ? resumo.substring(0, 177) + "..." : resumo;
    }

    private static boolean isBlank(String v) {
        return v == null || v.isBlank();
    }

    private static String trim(String v) {
        return isBlank(v) ? null : v.trim();
    }
}
