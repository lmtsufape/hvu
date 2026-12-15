package br.edu.ufape.hvu.sfar.farmaceutico.application;

import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AtualizarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CriarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoPerfilResponse;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoResumoResponse;

@Component
public class FarmaceuticoMapper {

    public Farmaceutico toEntity(CriarFarmaceuticoRequest request, String userId) {
        Farmaceutico entity = new Farmaceutico();
        entity.setNome(normalizarTextoObrigatorio(request.nome()));
        entity.setEmail(normalizarEmail(request.email()));
        entity.setCpf(normalizarTextoObrigatorio(request.cpf()));
        entity.setTelefone(normalizarTextoOpcional(request.telefone()));
        entity.setCrf(normalizarCrf(request.crf()));
        entity.setUserId(userId);
        entity.setDeleted(false);
        entity.setAtivo(true);
        return entity;
    }

    public void updateEntity(AtualizarFarmaceuticoRequest request, Farmaceutico entity) {
        entity.atualizarDadosPerfil(
                normalizarTextoObrigatorio(request.nome()),
                normalizarEmail(request.email()),
                normalizarTextoOpcional(request.telefone()),
                normalizarCrf(request.crf())
        );
    }

    public FarmaceuticoPerfilResponse toPerfilResponse(Farmaceutico entity) {
        if (entity == null) {
            return null;
        }
        return new FarmaceuticoPerfilResponse(
                entity.getId(),
                entity.getNome(),
                entity.getEmail(),
                entity.getCpf(),
                entity.getTelefone(),
                entity.getCrf(),
                entity.isAtivo()
        );
    }

    public FarmaceuticoResumoResponse toResumoResponse(Farmaceutico entity) {
        if (entity == null) {
            return null;
        }
        return new FarmaceuticoResumoResponse(
                entity.getId(),
                entity.getNome(),
                entity.getEmail(),
                entity.getTelefone(),
                entity.getCrf(),
                entity.isAtivo()
        );
    }

    public List<FarmaceuticoResumoResponse> toResumoResponseList(List<Farmaceutico> entities) {
        if (entities == null) {
            return List.of();
        }
        return entities.stream().map(this::toResumoResponse).toList();
    }

    public static String normalizarCrf(String crf) {
        return crf == null ? null : crf.trim().toUpperCase();
    }

    public static String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    private String normalizarTextoObrigatorio(String valor) {
        return valor == null ? null : valor.trim();
    }

    private String normalizarTextoOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
