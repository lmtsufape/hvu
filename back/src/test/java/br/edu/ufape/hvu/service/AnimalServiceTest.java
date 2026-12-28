package br.edu.ufape.hvu.service;

import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.enums.OrigemAnimal;
import br.edu.ufape.hvu.controller.dto.response.PacienteFlatResponse;
import br.edu.ufape.hvu.repository.AnimalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnimalServiceTest {

    @Mock
    private AnimalRepository animalRepository;

    @InjectMocks
    private AnimalService animalService;

    @Test
    void deveRetornarAnimalQuandoExistir() {
        Animal animal = new Animal();
        animal.setId(1L);
        animal.setNome("Rex");

        when(animalRepository.findById(1L)).thenReturn(Optional.of(animal));

        Animal resultado = animalService.findAnimalById(1L);

        assertThat(resultado).isNotNull();
        assertThat(resultado.getId()).isEqualTo(1L);
        assertThat(resultado.getNome()).isEqualTo("Rex");
        verify(animalRepository).findById(1L);
    }

    @Test
    void deveLancarIdNotFoundExceptionQuandoNaoExistir() {
        when(animalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> animalService.findAnimalById(99L))
                .isInstanceOf(IdNotFoundException.class);
    }

    @Test
    void deveBuscarPacientesFlatSemOrigem() {
        List<PacienteFlatResponse> mockList = List.of(
                new PacienteFlatResponse(1L, "Rex", "Canina", "Pastor Alemão", "001", "João Tutor")
        );
        when(animalRepository.findPacientesFlat("Rex", null)).thenReturn(mockList);

        List<PacienteFlatResponse> resultado = animalService.findPacientesFlat(" Rex ", " ", null);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).animalNome()).isEqualTo("Rex");
        assertThat(resultado.get(0).codigoProntuario()).isEqualTo("001");
        assertThat(resultado.get(0).tutorNome()).isEqualTo("João Tutor");
        verify(animalRepository).findPacientesFlat("Rex", null);
    }

    @Test
    void deveBuscarPacientesFlatComOrigem() {
        List<PacienteFlatResponse> mockList = List.of(
                new PacienteFlatResponse(2L, "Mimi", "Felina", "Siamês", "002SIL", "Maria Tutora")
        );
        when(animalRepository.findPacientesFlatByOrigem(OrigemAnimal.HVU, null, "Siamês")).thenReturn(mockList);

        List<PacienteFlatResponse> resultado = animalService.findPacientesFlat(null, "Siamês", OrigemAnimal.HVU);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).animalNome()).isEqualTo("Mimi");
        assertThat(resultado.get(0).codigoProntuario()).isEqualTo("002SIL");
        assertThat(resultado.get(0).tutorNome()).isEqualTo("Maria Tutora");
        verify(animalRepository).findPacientesFlatByOrigem(OrigemAnimal.HVU, null, "Siamês");
    }
}
