package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AbrirSolicitacaoControladoRequest(
        @Positive(message = "Animal informado é inválido.")
        Long animalId,

        @NotEmpty(message = "Informe ao menos um medicamento controlado.")
        List<@Valid ItemSolicitacaoCreateRequest> itens,

        @Size(max = 2000, message = "Observações do médico devem ter no máximo 2000 caracteres.")
        String observacoesMedico,

        @Size(max = 500, message = "Justificativa fora do expediente deve ter no máximo 500 caracteres.")
        String justificativaForaExpediente,

        @Size(max = 500, message = "Justificativa técnica deve ter no máximo 500 caracteres.")
        String justificativaReservaPessoal,

        @Size(max = 120, message = "Setor deve ter no máximo 120 caracteres.")
        String setor,

        @Size(max = 180, message = "A identificação do paciente avulso deve ter no máximo 180 caracteres.")
        String pacienteAvulso,

        @Valid
        PacienteAvulsoDados pacienteAvulsoDados
) {
    public AbrirSolicitacaoControladoRequest(
            Long animalId,
            List<ItemSolicitacaoCreateRequest> itens,
            String observacoesMedico,
            String justificativaForaExpediente,
            String justificativaReservaPessoal) {
        this(animalId, itens, observacoesMedico, justificativaForaExpediente, justificativaReservaPessoal, null, null, null);
    }

    public AbrirSolicitacaoControladoRequest(
            Long animalId,
            List<ItemSolicitacaoCreateRequest> itens,
            String observacoesMedico,
            String justificativaForaExpediente,
            String justificativaReservaPessoal,
            String setor) {
        this(animalId, itens, observacoesMedico, justificativaForaExpediente, justificativaReservaPessoal, setor, null, null);
    }

    public AbrirSolicitacaoControladoRequest(
            Long animalId,
            List<ItemSolicitacaoCreateRequest> itens,
            String observacoesMedico,
            String justificativaForaExpediente,
            String justificativaReservaPessoal,
            String setor,
            String pacienteAvulso) {
        this(animalId, itens, observacoesMedico, justificativaForaExpediente, justificativaReservaPessoal, setor, pacienteAvulso, null);
    }
}
