package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.repository.MedicoRepository;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MedicoLookupAdapter implements MedicoLookupPort {

    private final MedicoRepository medicoRepository;

    @Override
    public Optional<MedicoResumoSfar> buscarPorId(long medicoId) {
        return medicoRepository.findById(medicoId).map(this::toResumo);
    }

    @Override
    public Optional<MedicoResumoSfar> buscarPorUserId(String userId) {
        return buscarEntidadePorUserId(userId).map(this::toResumo);
    }

    @Override
    public Optional<Medico> buscarEntidadePorUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(medicoRepository.findByUserId(userId))
                .filter(m -> !Boolean.TRUE.equals(m.getDeleted()));
    }

    @Override
    public Optional<Medico> buscarEntidadePorId(long medicoId) {
        return medicoRepository.findById(medicoId)
                .filter(m -> !Boolean.TRUE.equals(m.getDeleted()));
    }

    @Override
    public List<MedicoResumoSfar> listarTodos() {
        return listarEntidadesAtivas().stream()
                .map(this::toResumo)
                .toList();
    }

    @Override
    public List<Medico> listarEntidadesAtivas() {
        return medicoRepository.findAll().stream()
                .filter(m -> !Boolean.TRUE.equals(m.getDeleted()))
                .sorted(Comparator.comparing(
                        m -> m.getNome() == null ? "" : m.getNome(),
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    public boolean existeEmailEmUso(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        String alvo = email.trim().toLowerCase();
        return listarEntidadesAtivas().stream()
                .anyMatch(m -> m.getEmail() != null && m.getEmail().trim().toLowerCase().equals(alvo));
    }

    @Override
    public boolean existeCpfEmUso(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return false;
        }
        String digitosAlvo = cpf.replaceAll("\\D", "");
        return listarEntidadesAtivas().stream()
                .anyMatch(m -> {
                    if (m.getCpf() == null) {
                        return false;
                    }
                    String digitosExistente = m.getCpf().replaceAll("\\D", "");
                    return !digitosAlvo.isEmpty()
                            ? digitosExistente.equals(digitosAlvo)
                            : m.getCpf().trim().equalsIgnoreCase(cpf.trim());
                });
    }

    @Override
    public boolean existeCrmvEmUso(String crmv) {
        if (crmv == null || crmv.isBlank()) {
            return false;
        }
        String alvo = crmv.trim().toUpperCase();
        return listarEntidadesAtivas().stream()
                .anyMatch(m -> m.getCrmv() != null && m.getCrmv().trim().toUpperCase().equals(alvo));
    }

    @Override
    public Medico salvar(Medico medico) {
        return medicoRepository.save(medico);
    }

    private MedicoResumoSfar toResumo(Medico medico) {
        return new MedicoResumoSfar(
                medico.getId(),
                medico.getUserId(),
                medico.getNome(),
                medico.getCrmv(),
                medico.getEmail()
        );
    }
}
