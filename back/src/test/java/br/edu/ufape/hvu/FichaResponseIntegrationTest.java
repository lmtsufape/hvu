package br.edu.ufape.hvu;

import br.edu.ufape.hvu.controller.dto.response.FichaResponse;
import br.edu.ufape.hvu.facade.Facade;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.Ficha;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.model.enums.OrigemAnimal;
import br.edu.ufape.hvu.model.enums.TipoAnimal;
import br.edu.ufape.hvu.repository.AnimalRepository;
import br.edu.ufape.hvu.repository.FichaRepository;
import br.edu.ufape.hvu.repository.MedicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
class FichaResponseIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.0")
            .withDatabaseName("hvu_test")
            .withUsername("postgres")
            .withPassword("password")
            .withUrlParam("stringtype", "unspecified");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private AnimalRepository animalRepository;

    @Autowired
    private MedicoRepository medicoRepository;

    @Autowired
    private FichaRepository fichaRepository;

    @Autowired
    private Facade facade;

    @BeforeEach
    void limparBanco() {
        fichaRepository.deleteAll();
        animalRepository.deleteAll();
        medicoRepository.deleteAll();
    }

    @Test
    @Transactional
    void fichaResponseRetornaMedicoEAnimalId() {
        Medico criador = criarMedico("Criador", "criador@example.com", "criador-user");
        Animal animal = criarAnimal();

        Ficha ficha = new Ficha();
        ficha.setNome("Ficha Clínica Médica");
        ficha.setConteudo("{}");
        ficha.setDataHora(LocalDateTime.now());
        ficha.setAnimal(animal);
        ficha.setMedico(criador);
        fichaRepository.save(ficha);

        FichaResponse response = new FichaResponse(ficha);

        assertEquals("Criador", response.getMedico().getNome());
        assertEquals(animal.getId(), response.getAnimalId());

        FichaResponse batchedResponse = facade.toFichaResponses(List.of(ficha)).get(0);
        assertEquals("Criador", batchedResponse.getMedico().getNome());
        assertEquals(animal.getId(), batchedResponse.getAnimalId());
    }

    private Medico criarMedico(String nome, String email, String userId) {
        Medico medico = new Medico();
        medico.setNome(nome);
        medico.setEmail(email);
        medico.setUserId(userId);
        medico.setCrmv("1234");
        return medicoRepository.save(medico);
    }

    private Animal criarAnimal() {
        Animal animal = new Animal();
        animal.setNome("Paciente Teste");
        animal.setSexo("Macho");
        animal.setPeso(10.0);
        animal.setTipo(TipoAnimal.COMUM);
        animal.setOrigemAnimal(OrigemAnimal.HVU);
        return animalRepository.save(animal);
    }

}
