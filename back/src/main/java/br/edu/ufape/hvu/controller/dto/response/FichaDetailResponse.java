package br.edu.ufape.hvu.controller.dto.response;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FichaDetailResponse {
    private long id;
    private String nome;
    private String conteudo;
    private LocalDateTime dataHora;

    private AgendamentoDetailResponse agendamento;
    private MedicoDetailResponse medico;
    private MedicoDetailResponse medicoResponsavel;
    private AnimalResponseFix animal;
}
