package br.edu.ufape.hvu.controller.dto.response;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Builder
public class AgendamentoDetailResponse {
    private long id;
    private String status;
    private AnimalResponseFix animal;
    private boolean tipoEspecial;

    @DateTimeFormat(pattern = "dd/MM/yyyy hh:mm")
    private LocalDateTime dataVaga;
}
