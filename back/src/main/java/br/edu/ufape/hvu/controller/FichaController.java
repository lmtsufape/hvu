package br.edu.ufape.hvu.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import br.edu.ufape.hvu.facade.Facade;
import br.edu.ufape.hvu.controller.dto.request.FichaCreateRequest;
import br.edu.ufape.hvu.controller.dto.response.FichaDetailResponse;
import br.edu.ufape.hvu.controller.dto.response.FichaResponse;

@Validated
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FichaController {
    private final Facade facade;

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA')")
    @GetMapping("/ficha")
    public List<FichaResponse> getAllFicha() {
        return facade.toFichaResponses(facade.getAllFicha());
    }

    @PreAuthorize("hasRole('MEDICO')")
    @PostMapping("/ficha")
    public FichaDetailResponse createFicha(@Valid @RequestBody FichaCreateRequest newObj) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Jwt principal = (Jwt) authentication.getPrincipal();

        return facade.saveFicha(newObj, principal.getSubject());
    }

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA')")
    @GetMapping("/ficha/{id}")
    public FichaResponse getFichaById(@PathVariable @Positive(message = "ID da ficha deve ser positivo") Long id) {
        return new FichaResponse(facade.findFichaById(id));
    }

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA', 'TUTOR')")
    @GetMapping("/ficha/animal/{animalId}")
    public List<FichaResponse> findFichasByAnimalId(
            @PathVariable @Positive(message = "ID do animal deve ser positivo") Long animalId) {
        return facade.toFichaResponses(facade.findFichasByAnimalId(animalId));
    }

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA')")
    @GetMapping("/ficha/medico/{medicoId}")
    public List<FichaResponse> findFichasByMedicoId(
            @PathVariable @Positive(message = "ID do médico deve ser positivo") Long medicoId) {
        return facade.toFichaResponses(facade.findFichasByMedicoId(medicoId));
    }

    @PreAuthorize("hasRole('MEDICO')")
    @PatchMapping("/ficha/{id}")
    public FichaDetailResponse updateFicha(@PathVariable @Positive(message = "ID da ficha deve ser positivo") Long id, @Valid @RequestBody FichaCreateRequest obj) {
        return facade.updateFicha(obj, id);
    }

    @PreAuthorize("hasRole('MEDICO')")
    @DeleteMapping("/ficha/{id}")
    public String deleteFicha(@PathVariable @Positive(message = "ID da ficha deve ser positivo") Long id) {
        facade.deleteFicha(id);
        return "";
    }

}
