package br.edu.ufape.hvu.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import br.edu.ufape.hvu.facade.Facade;
import br.edu.ufape.hvu.controller.dto.request.FichaCreateRequest;
import br.edu.ufape.hvu.controller.dto.request.FichaRequest;
import br.edu.ufape.hvu.controller.dto.response.FichaDetailResponse;
import br.edu.ufape.hvu.controller.dto.response.FichaResponse;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FichaController {
    private final Facade facade;

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA')")
    @GetMapping("/ficha")
    public List<FichaResponse> getAllFicha() {
        return facade.getAllFicha()
                .stream()
                .map(FichaResponse::new)
                .toList();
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
    public FichaResponse getFichaById(@PathVariable Long id) {
        return new FichaResponse(facade.findFichaById(id));
    }

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA', 'TUTOR')")
    @GetMapping("/ficha/animal/{animalId}")
    public List<FichaResponse> findFichasByAnimalId(@PathVariable Long animalId) {
        return facade.findFichasByAnimalId(animalId)
                .stream()
                .map(FichaResponse::new)
                .toList();
    }

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA')")
    @GetMapping("/ficha/agendamento/{agendamentoId}")
    public List<FichaResponse> findFichasByAgendamentoId(@PathVariable Long agendamentoId) {
        return facade.findFichasByAgendamentoId(agendamentoId)
                .stream()
                .map(FichaResponse::new)
                .toList();
    }

    @PreAuthorize("hasAnyRole('MEDICO', 'PATOLOGISTA')")
    @GetMapping("/ficha/medico/{medicoId}")
    public List<FichaResponse> findFichasByMedicoId(@PathVariable Long medicoId) {
        return facade.findFichasByMedicoId(medicoId)
                .stream()
                .map(FichaResponse::new)
                .toList();
    }

    @PreAuthorize("hasRole('MEDICO')")
    @PatchMapping("/ficha/{id}")
    public FichaResponse updateFicha(@PathVariable Long id, @Valid @RequestBody FichaRequest obj) {
        return new FichaResponse(facade.updateFicha(obj, id));
    }

    @PreAuthorize("hasRole('MEDICO')")
    @DeleteMapping("/ficha/{id}")
    public String deleteFicha(@PathVariable Long id) {
        facade.deleteFicha(id);
        return "";
    }

}
