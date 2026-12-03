package br.edu.ufape.hvu.controller.dto.request;

import java.time.LocalDateTime;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = false)
public class FichaCreateRequest {

    @NotBlank(message = "Nome da ficha não pode estar em branco")
    private String nome;

    @NotNull(message = "Conteúdo da ficha é obrigatório")
    private Map<String, Object> conteudo;

    private LocalDateTime dataHora;

    // Recebe diretamente o ID do animal existente (obrigatório e positivo)
    @NotNull(message = "ID do animal é obrigatório")
    @Positive(message = "ID do animal deve ser um número positivo")
    private Long animalId;

}
