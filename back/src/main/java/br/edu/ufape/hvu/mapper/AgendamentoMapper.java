package br.edu.ufape.hvu.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.controller.dto.request.AgendamentoCreateRequest;
import br.edu.ufape.hvu.controller.dto.response.AgendamentoDetailResponse;
import br.edu.ufape.hvu.model.Agendamento;

@Component
public class AgendamentoMapper {

    private final AnimalMapper animalMapper;

    public AgendamentoMapper(AnimalMapper animalMapper) {
        this.animalMapper = animalMapper;
    }

    public Agendamento toEntity(AgendamentoCreateRequest request) {
        if (request == null) {
            return null;
        }

        Agendamento agendamento = new Agendamento();
        agendamento.setId(request.getId());
        aplicarCamposSimples(request, agendamento);
        return agendamento;
    }

    public void updateEntity(AgendamentoCreateRequest request, Agendamento agendamento) {
        if (request == null || agendamento == null) {
            return;
        }

        aplicarCamposSimples(request, agendamento);
    }

    public AgendamentoDetailResponse toResponse(Agendamento agendamento) {
        if (agendamento == null) {
            return null;
        }

        return AgendamentoDetailResponse.builder()
                .id(agendamento.getId())
                .status(agendamento.getStatus())
                .animal(agendamento.getAnimal() != null
                        ? animalMapper.toResponse(agendamento.getAnimal())
                        : null)
                .tipoEspecial(agendamento.isTipoEspecial())
                .dataVaga(agendamento.getDataVaga())
                .build();
    }

    public List<AgendamentoDetailResponse> toResponseList(List<Agendamento> agendamentos) {
        if (agendamentos == null) {
            return List.of();
        }

        return agendamentos.stream()
                .map(this::toResponse)
                .toList();
    }

    private void aplicarCamposSimples(AgendamentoCreateRequest request, Agendamento agendamento) {
        agendamento.setStatus(request.getStatus());
        agendamento.setTipoEspecial(request.isTipoEspecial());
        agendamento.setDataVaga(request.getDataVaga());
        // animal é entidade relacionada existente; a associação deve ser feita
        // na camada de serviço/Facade.
    }
}
