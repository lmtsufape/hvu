package br.edu.ufape.hvu.repository.seeders;

import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.Ficha;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.model.enums.TipoFicha;
import br.edu.ufape.hvu.repository.AnimalRepository;
import br.edu.ufape.hvu.repository.FichaRepository;
import br.edu.ufape.hvu.repository.MedicoRepository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.javafaker.Faker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class FichaSeeder {
    private final FichaRepository fichaRepository;
    private final AnimalRepository animalRepository;
    private final MedicoRepository medicoRepository;

    public void init(){
        if(fichaRepository.count() > 0){
            return;
        }

        List<Animal> animais = animalRepository.findAll();
        if (animais.isEmpty()) {
            throw new RuntimeException("Nenhum animal disponível para vincular às fichas.");
        }

        List<Medico> medicos = medicoRepository.findAll();
        if (medicos.isEmpty()) {
            throw new RuntimeException("Nenhum medico disponível para vincular às fichas.");
        }

        Faker faker = new Faker();
        TipoFicha[] tipos = TipoFicha.values();
        ObjectMapper mapper = new ObjectMapper();

        for (int i = 0; i < 3; i++) {
            Ficha ficha = new Ficha();

            TipoFicha tipoFichaAleatorio = tipos[faker.random().nextInt(tipos.length)];
            ficha.setNome(tipoFichaAleatorio.toString());

            Map<String, Object> conteudo = new HashMap<>();
            conteudo.put("peso", faker.number().randomDouble(1, 50, 100));
            conteudo.put("queixa_principal", faker.lorem().sentence());
            conteudo.put("historico_medico_previo", faker.lorem().sentence());

            try {
                String conteudoJson = mapper.writeValueAsString(conteudo);
                ficha.setConteudo(conteudoJson);
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Erro ao criar JSON de conteúdo da ficha", e);
            }

            ficha.setDataHora(LocalDateTime.parse("2025-04-08T10:00:00"));

            Animal animalAleatorio = animais.get(faker.random().nextInt(animais.size()));
            ficha.setAnimal(animalAleatorio);

            Medico medicoAleatorio = medicos.get(faker.random().nextInt(medicos.size()));
            ficha.setMedico(medicoAleatorio);

            fichaRepository.save(ficha);
        }
    }
}
