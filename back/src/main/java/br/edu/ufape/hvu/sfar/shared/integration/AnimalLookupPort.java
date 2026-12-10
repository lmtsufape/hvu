package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Optional;

public interface AnimalLookupPort {
    Optional<AnimalResumoSfar> buscarPorId(long animalId);
}
