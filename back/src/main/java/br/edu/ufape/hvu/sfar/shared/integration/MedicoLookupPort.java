package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Optional;

public interface MedicoLookupPort {
    Optional<MedicoResumoSfar> buscarPorId(long medicoId);

    Optional<MedicoResumoSfar> buscarPorUserId(String userId);
}
