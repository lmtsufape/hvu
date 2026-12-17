package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.repository.AnimalRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AnimalLookupAdapter implements AnimalLookupPort {

    private final AnimalRepository animalRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<AnimalResumoSfar> buscarPorId(long animalId) {
        return animalRepository.findById(animalId).map(this::toResumo);
    }

    @Override
    public Optional<Animal> buscarEntidadePorId(long animalId) {
        return animalRepository.findById(animalId);
    }

    @Override
    public List<AnimalResumoSfar> pesquisarPorTermo(String termo, int limite) {
        int maxResults = Math.max(1, Math.min(limite, 50));
        String pattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";

        return entityManager.createQuery("""
                SELECT new br.edu.ufape.hvu.sfar.shared.integration.AnimalResumoSfar(
                    a.id,
                    a.nome,
                    a.codigoProntuario,
                    e.nome,
                    r.nome,
                    a.peso,
                    a.sexo,
                    a.dataNascimento,
                    a.castrado,
                    a.alergias,
                    CAST(a.tipo AS string),
                    CAST(a.origemAnimal AS string)
                )
                FROM Animal a
                LEFT JOIN a.raca r
                LEFT JOIN r.especie e
                WHERE (:pattern = '' OR
                       LOWER(a.nome) LIKE :pattern OR
                       LOWER(COALESCE(a.codigoProntuario, '')) LIKE :pattern)
                ORDER BY a.nome ASC, a.id DESC
                """, AnimalResumoSfar.class)
                .setParameter("pattern", pattern)
                .setMaxResults(maxResults)
                .getResultList();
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
                racaNome,
                animal.getPeso(),
                animal.getSexo(),
                animal.getDataNascimento(),
                animal.isCastrado(),
                animal.getAlergias(),
                animal.getTipo() != null ? animal.getTipo().name() : null,
                animal.getOrigemAnimal() != null ? animal.getOrigemAnimal().name() : null
        );
    }
}
