package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.repository.MedicoRepository;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MedicoLookupAdapter implements MedicoLookupPort {

    private final MedicoRepository medicoRepository;

    @Override
    public Optional<MedicoResumoSfar> buscarPorId(long medicoId) {
        return medicoRepository.findById(medicoId).map(this::toResumo);
    }

    @Override
    public Optional<MedicoResumoSfar> buscarPorUserId(String userId) {
        return buscarEntidadePorUserId(userId).map(this::toResumo);
    }

    @Override
    public Optional<Medico> buscarEntidadePorUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(medicoRepository.findByUserId(userId));
    }

    @Override
    public Optional<Medico> buscarEntidadePorId(long medicoId) {
        return medicoRepository.findById(medicoId)
                .filter(m -> !Boolean.TRUE.equals(m.getDeleted()));
    }

    @Override
    public List<MedicoResumoSfar> listarTodos() {
        return medicoRepository.findAll().stream()
                .filter(m -> !Boolean.TRUE.equals(m.getDeleted()))
                .sorted(Comparator.comparing(Medico::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(this::toResumo)
                .toList();
    }

    private MedicoResumoSfar toResumo(Medico medico) {
        return new MedicoResumoSfar(
                medico.getId(),
                medico.getUserId(),
                medico.getNome(),
                medico.getCrmv(),
                medico.getEmail()
        );
    }
}
