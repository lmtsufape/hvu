package br.edu.ufape.hvu.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.controller.dto.request.FichaCreateRequest;
import br.edu.ufape.hvu.controller.dto.response.FichaDetailResponse;
import br.edu.ufape.hvu.model.Ficha;
import br.edu.ufape.hvu.model.Medico;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class FichaMapper {

    private final AnimalMapper animalMapper;
    private final AgendamentoMapper agendamentoMapper;
    private final MedicoMapper medicoMapper;
    private final ObjectMapper objectMapper;

    public FichaMapper(
            AnimalMapper animalMapper,
            AgendamentoMapper agendamentoMapper,
            MedicoMapper medicoMapper,
            ObjectMapper objectMapper
    ) {
        this.animalMapper = animalMapper;
        this.agendamentoMapper = agendamentoMapper;
        this.medicoMapper = medicoMapper;
        this.objectMapper = objectMapper;
    }

    public Ficha toEntity(FichaCreateRequest request) {
        if (request == null) {
            return null;
        }

        Ficha ficha = new Ficha();

        aplicarCamposSimples(request, ficha);

        return ficha;
    }

    public void updateEntity(FichaCreateRequest request, Ficha ficha) {
        if (request == null || ficha == null) {
            return;
        }

        aplicarCamposSimples(request, ficha);
    }

    public FichaDetailResponse toResponse(Ficha ficha, Medico medicoResponsavel) {
        if (ficha == null) {
            return null;
        }

        return FichaDetailResponse.builder()
                .id(ficha.getId())
                .nome(ficha.getNome())
                .conteudo(ficha.getConteudo())
                .dataHora(ficha.getDataHora())
                .agendamento(agendamentoMapper.toResponse(ficha.getAgendamento()))
                .medico(medicoMapper.toResponse(ficha.getMedico()))
                .medicoResponsavel(medicoMapper.toResponse(medicoResponsavel))
                .animal(animalMapper.toResponse(ficha.getAnimal()))
                .build();
    }

    public List<FichaDetailResponse> toResponseList(
            List<Ficha> fichas,
            Map<Long, Medico> medicosResponsaveisPorFichaId) {
        if (fichas == null) {
            return List.of();
        }

        Map<Long, Medico> responsaveis = medicosResponsaveisPorFichaId == null
                ? Map.of()
                : medicosResponsaveisPorFichaId;

        return fichas.stream()
                .map(ficha -> toResponse(ficha, responsaveis.get(ficha.getId())))
                .toList();
    }

    private void aplicarCamposSimples(FichaCreateRequest request, Ficha ficha) {
        ficha.setNome(request.getNome());
        ficha.setConteudo(convertConteudoToJson(request.getConteudo()));
        ficha.setDataHora(request.getDataHora());
    }

    private String convertConteudoToJson(Map<String, Object> conteudo) {
        if (conteudo == null) {
            return null;
        }

        try {
            return objectMapper.writeValueAsString(conteudo);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(
                    "Erro ao converter o campo 'conteudo' para JSON válido.",
                    e
            );
        }
    }
}
