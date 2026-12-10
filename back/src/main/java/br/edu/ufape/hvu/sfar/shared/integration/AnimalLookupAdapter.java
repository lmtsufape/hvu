package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Optional;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.repository.AnimalRepository;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AnimalLookupAdapter implements AnimalLookupPort {

    private final AnimalRepository animalRepository;

    @Override
    public Optional<AnimalResumoSfar> buscarPorId(long animalId) {
        return animalRepository.findById(animalId).map(this::toResumo);
    }

    private AnimalResumoSfar toResumo(Animal animal) {
        String racaNome = animal.getRaca() != null ? animal.getRaca().getNome() : null;
        String especieNome = animal.getRaca() != null && animal.getRaca().getEspecie() != null
                ? animal.getRaca().getEspecie().getNome()
                : null;
        return new AnimalResumoSfar(
                animal.getId(),
                animal.getNome(),
                animal.getCodigoProntuario(),
                especieNome,
                racaNome
        );
    }
}
