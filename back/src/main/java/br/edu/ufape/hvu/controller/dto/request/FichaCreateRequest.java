package br.edu.ufape.hvu.controller.dto.request;

import java.time.LocalDateTime;
import java.util.Map;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class FichaCreateRequest {

    @NotBlank(message = "Nome da ficha não pode estar em branco")
    private String nome;

    @NotNull(message = "Conteúdo da ficha é obrigatório")
    private Map<String, Object> conteudo;

    @NotNull(message = "Data e hora são obrigatórias")
    private LocalDateTime dataHora;

    // Recebe apenas o ID do agendamento (opcional)
    private Long agendamentoId;

    // Recebe diretamente o ID do animal existente (obrigatório)
    @NotNull(message = "ID do animal é obrigatório")
    private Long animalId;
}
