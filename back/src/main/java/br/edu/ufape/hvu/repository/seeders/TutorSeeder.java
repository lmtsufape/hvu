package br.edu.ufape.hvu.repository.seeders;

import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.Endereco;
import br.edu.ufape.hvu.model.Tutor;
import br.edu.ufape.hvu.repository.AnimalRepository;
import br.edu.ufape.hvu.repository.TutorRepository;
import com.github.javafaker.Faker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TutorSeeder {
    private final AnimalRepository animalRepository;
    private final TutorRepository tutorRepository;
    private final UsuarioSeeder usuarioSeeder;

    public void init() {
        if (tutorRepository.count() > 0) {
            return;
        }

        Faker faker = SeederDataGenerator.novoFakerPtBr();
        Endereco endereco = usuarioSeeder.criarEndereco(faker);
        List<Animal> animais = animalRepository.findAll();
        Tutor tutor = criarTutor(faker, endereco, animais);
        tutorRepository.save(tutor);
    }

    protected Tutor criarTutor(Faker faker, Endereco endereco, List<Animal> animais) {
        Tutor tutor = new Tutor();
        tutor.setNome("Tutor HVU");
        tutor.setEmail("tutor@tutor.com");
        tutor.setTelefone(SeederDataGenerator.gerarCelularPtBr());
        tutor.setDeleted(false);
        tutor.setCpf(SeederDataGenerator.gerarCpfValido());
        tutor.setEndereco(endereco);
        tutor.setAnimais(animais);
        tutor.setRg(SeederDataGenerator.gerarRgValido());
        tutor.setUserId("6008c99e-7907-441f-b212-cec0d2b0687e");
        return tutor;
    }
}
