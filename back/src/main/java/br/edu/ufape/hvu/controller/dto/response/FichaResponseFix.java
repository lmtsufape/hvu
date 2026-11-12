package br.edu.ufape.hvu.controller.dto.response;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FichaResponseFix {
    private long id;
    private String nome;
    private String conteudo;
    private LocalDateTime dataHora;

    private AgendamentoResponse agendamento;
    private MedicoResponse medico;
    private MedicoResponse medicoResponsavel;
    private AnimalResponseFix animal;
}
