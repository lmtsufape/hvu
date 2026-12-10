package br.edu.ufape.hvu.sfar.shared.integration;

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
        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(medicoRepository.findByUserId(userId)).map(this::toResumo);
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
