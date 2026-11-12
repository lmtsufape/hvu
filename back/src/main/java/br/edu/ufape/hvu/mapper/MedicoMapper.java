package br.edu.ufape.hvu.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.controller.dto.request.EnderecoRequest;
import br.edu.ufape.hvu.controller.dto.request.MedicoCreateRequest;
import br.edu.ufape.hvu.controller.dto.response.EnderecoResponse;
import br.edu.ufape.hvu.controller.dto.response.EspecialidadeResponse;
import br.edu.ufape.hvu.controller.dto.response.InstituicaoResponse;
import br.edu.ufape.hvu.controller.dto.response.MedicoDetailResponse;
import br.edu.ufape.hvu.model.Endereco;
import br.edu.ufape.hvu.model.Especialidade;
import br.edu.ufape.hvu.model.Instituicao;
import br.edu.ufape.hvu.model.Medico;

@Component
public class MedicoMapper {

    public Medico toEntity(MedicoCreateRequest request) {
        if (request == null) {
            return null;
        }

        Medico medico = new Medico();
        aplicarCamposSimples(request, medico);
        medico.setEndereco(toEndereco(request.getEndereco()));
        return medico;
    }

    public void updateEntity(MedicoCreateRequest request, Medico medico) {
        if (request == null || medico == null) {
            return;
        }

        aplicarCamposSimples(request, medico);

        if (request.getEndereco() != null) {
            medico.setEndereco(toEndereco(request.getEndereco()));
        }
    }

    public MedicoDetailResponse toResponse(Medico medico) {
        if (medico == null) {
            return null;
        }

        return MedicoDetailResponse.builder()
                .id(medico.getId())
                .email(medico.getEmail())
                .cpf(medico.getCpf())
                .telefone(medico.getTelefone())
                .nome(medico.getNome())
                .userId(medico.getUserId())
                .endereco(toEnderecoResponse(medico.getEndereco()))
                .crmv(medico.getCrmv())
                .especialidade(medico.getEspecialidade() == null
                        ? null
                        : medico.getEspecialidade().stream()
                                .map(this::toEspecialidadeResponse)
                                .toList())
                .instituicao(toInstituicaoResponse(medico.getInstituicao()))
                .build();
    }

    public List<MedicoDetailResponse> toResponseList(List<Medico> medicos) {
        if (medicos == null) {
            return List.of();
        }

        return medicos.stream()
                .map(this::toResponse)
                .toList();
    }

    private void aplicarCamposSimples(MedicoCreateRequest request, Medico medico) {
        medico.setEmail(request.getEmail());
        medico.setCpf(request.getCpf());
        medico.setTelefone(request.getTelefone());
        medico.setNome(request.getNome());
        medico.setUserId(request.getUserId());
        medico.setCrmv(request.getCrmv());
        // especialidade e instituicao são entidades relacionadas existentes;
        // a associação deve ser feita na camada de serviço/Facade.
    }

    private Endereco toEndereco(EnderecoRequest request) {
        if (request == null) {
            return null;
        }

        Endereco endereco = new Endereco();
        endereco.setId(request.getId());
        endereco.setCep(request.getCep());
        endereco.setRua(request.getRua());
        endereco.setEstado(request.getEstado());
        endereco.setCidade(request.getCidade());
        endereco.setNumero(request.getNumero());
        endereco.setBairro(request.getBairro());
        return endereco;
    }

    private EnderecoResponse toEnderecoResponse(Endereco endereco) {
        if (endereco == null) {
            return null;
        }

        EnderecoResponse response = new EnderecoResponse();
        response.setId(endereco.getId());
        response.setCep(endereco.getCep());
        response.setRua(endereco.getRua());
        response.setEstado(endereco.getEstado());
        response.setCidade(endereco.getCidade());
        response.setNumero(endereco.getNumero());
        response.setBairro(endereco.getBairro());
        return response;
    }

    private EspecialidadeResponse toEspecialidadeResponse(Especialidade especialidade) {
        if (especialidade == null) {
            return null;
        }

        EspecialidadeResponse response = new EspecialidadeResponse();
        response.setId(especialidade.getId());
        response.setNome(especialidade.getNome());
        response.setDescricao(especialidade.getDescricao());
        return response;
    }

    private InstituicaoResponse toInstituicaoResponse(Instituicao instituicao) {
        if (instituicao == null) {
            return null;
        }

        InstituicaoResponse response = new InstituicaoResponse();
        response.setId(instituicao.getId());
        response.setNome(instituicao.getNome());
        response.setEndereco(toEnderecoResponse(instituicao.getEndereco()));
        return response;
    }
}
