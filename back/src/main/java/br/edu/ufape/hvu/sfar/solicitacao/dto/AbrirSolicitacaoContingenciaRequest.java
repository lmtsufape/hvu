package br.edu.ufape.hvu.sfar.solicitacao.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import br.edu.ufape.hvu.sfar.solicitacao.domain.CategoriaSolicitacao;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record AbrirSolicitacaoContingenciaRequest(
        @Positive(message = "Animal informado é inválido.")
        Long animalId,

        CategoriaSolicitacao categoria,

        @NotBlank(message = "Informe o motivo da contingência.")
        @Size(max = 120, message = "Motivo da contingência deve ter no máximo 120 caracteres.")
        String motivoContingencia,

        @NotBlank(message = "A justificativa detalhada da contingência é obrigatória.")
        @Size(max = 2000, message = "Justificativa da contingência deve ter no máximo 2000 caracteres.")
        String justificativaContingencia,

        @Size(max = 2000, message = "Observações do médico devem ter no máximo 2000 caracteres.")
        String observacoesMedico,

        @NotEmpty(message = "Informe ao menos um item para a solicitação em contingência.")
        List<@Valid ItemSolicitacaoCreateRequest> itens,

        @Size(max = 120, message = "Setor deve ter no máximo 120 caracteres.")
        String setor,

        @Positive(message = "Médico responsável informado é inválido.")
        Long medicoId,

        @Size(max = 180, message = "A identificação do paciente avulso deve ter no máximo 180 caracteres.")
        String pacienteAvulso,

        @Valid
        PacienteAvulsoDados pacienteAvulsoDados,

        LocalDateTime dataHoraOcorrencia
) {
    public AbrirSolicitacaoContingenciaRequest(
            Long animalId,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens) {
        this(animalId, categoria, motivoContingencia, justificativaContingencia, observacoesMedico, itens, null, null, null, null, null);
    }

    public AbrirSolicitacaoContingenciaRequest(
            Long animalId,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens,
            String setor) {
        this(animalId, categoria, motivoContingencia, justificativaContingencia, observacoesMedico, itens, setor, null, null, null, null);
    }

    public AbrirSolicitacaoContingenciaRequest(
            Long animalId,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens,
            String setor,
            Long medicoId) {
        this(animalId, categoria, motivoContingencia, justificativaContingencia, observacoesMedico, itens, setor, medicoId, null, null, null);
    }

    public AbrirSolicitacaoContingenciaRequest(
            Long animalId,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            String observacoesMedico,
            List<ItemSolicitacaoCreateRequest> itens,
            String setor,
            Long medicoId,
            String pacienteAvulso) {
        this(animalId, categoria, motivoContingencia, justificativaContingencia, observacoesMedico, itens, setor, medicoId, pacienteAvulso, null, null);
    }
}
