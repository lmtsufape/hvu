package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.List;
import java.util.Optional;
import br.edu.ufape.hvu.model.Animal;

public interface AnimalLookupPort {
    Optional<AnimalResumoSfar> buscarPorId(long animalId);

    Optional<Animal> buscarEntidadePorId(long animalId);

    List<AnimalResumoSfar> pesquisarPorTermo(String termo, int limite);
}
