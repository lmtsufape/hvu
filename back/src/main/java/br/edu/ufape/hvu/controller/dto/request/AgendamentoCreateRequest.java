package br.edu.ufape.hvu.controller.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
@NoArgsConstructor
public class AgendamentoCreateRequest {

    private long id;

    private String status;

    private boolean tipoEspecial;

    // Recebe apenas o ID do animal existente (obrigatório)
    @NotNull(message = "ID do animal é obrigatório")
    private Long animalId;

    @DateTimeFormat(pattern = "dd/MM/yyyy hh:mm")
    private LocalDateTime dataVaga;
}
