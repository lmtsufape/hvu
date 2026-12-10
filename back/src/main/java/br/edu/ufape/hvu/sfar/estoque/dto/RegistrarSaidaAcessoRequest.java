package br.edu.ufape.hvu.sfar.estoque.dto;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegistrarSaidaAcessoRequest(
        LocalDateTime dataHoraSaida
) {
}
