package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AbrirKitCirurgicoRequest(
        @Positive(message = "Animal informado é inválido.")
        Long animalId,

        @NotNull(message = "Informe a data e o horário do procedimento cirúrgico.")
        LocalDateTime dataProcedimento,

        boolean urgenciaKit,

        @Size(max = 500, message = "Justificativa de urgência deve ter no máximo 500 caracteres.")
        String justificativaUrgenciaKit,

        @Size(max = 2000, message = "Observações do médico devem ter no máximo 2000 caracteres.")
        String observacoesMedico,

        @NotEmpty(message = "Informe ao menos um item para o kit cirúrgico.")
        List<@Valid ItemSolicitacaoCreateRequest> itens,

        @Size(max = 120, message = "Setor deve ter no máximo 120 caracteres.")
        String setor,

        @Size(max = 180, message = "A identificação do paciente avulso deve ter no máximo 180 caracteres.")
        String pacienteAvulso,

        @Valid
        PacienteAvulsoDados pacienteAvulsoDados
) {
    public AbrirKitCirurgicoRequest(
            Long animalId,
            LocalDateTime dataProcedimento,
            boolean urgenciaKit,
            String justificativaUrgenciaKit,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens) {
        this(animalId, dataProcedimento, urgenciaKit, justificativaUrgenciaKit, observacoesMedico, itens, null, null, null);
    }

    public AbrirKitCirurgicoRequest(
            Long animalId,
            LocalDateTime dataProcedimento,
            boolean urgenciaKit,
            String justificativaUrgenciaKit,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens,
            String setor) {
        this(animalId, dataProcedimento, urgenciaKit, justificativaUrgenciaKit, observacoesMedico, itens, setor, null, null);
    }

    public AbrirKitCirurgicoRequest(
            Long animalId,
            LocalDateTime dataProcedimento,
            boolean urgenciaKit,
            String justificativaUrgenciaKit,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens,
            String setor,
            String pacienteAvulso) {
        this(animalId, dataProcedimento, urgenciaKit, justificativaUrgenciaKit, observacoesMedico, itens, setor, pacienteAvulso, null);
    }
}
