package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.Locale;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UsuarioLookupAdapter implements UsuarioLookupPort {

    private final UsuarioRepository usuarioRepository;

    @Override
    public boolean existePorUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return false;
        }
        return usuarioRepository.findByUserId(userId.trim()).isPresent();
    }

    @Override
    public boolean existePorEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return usuarioRepository.existsByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public boolean existePorEmailExcluindoId(String email, long excluirUsuarioId) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return usuarioRepository.existsByEmailIgnoreCaseAndIdNot(
                email.trim().toLowerCase(Locale.ROOT), excluirUsuarioId);
    }

    @Override
    public boolean existePorCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return false;
        }
        String digitosAlvo = cpf.replaceAll("\\D", "");
        String cpfTrim = cpf.trim();
        return usuarioRepository.findAll().stream()
                .filter(u -> !Boolean.TRUE.equals(u.getDeleted()))
                .anyMatch(u -> {
                    if (u.getCpf() == null || u.getCpf().isBlank()) {
                        return false;
                    }
                    if (!digitosAlvo.isEmpty()) {
                        return u.getCpf().replaceAll("\\D", "").equals(digitosAlvo);
                    }
                    return u.getCpf().trim().equalsIgnoreCase(cpfTrim);
                });
    }
}
