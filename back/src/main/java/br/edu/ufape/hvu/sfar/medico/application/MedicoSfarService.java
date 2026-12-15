package br.edu.ufape.hvu.sfar.medico.application;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.sfar.medico.dto.CriarMedicoSfarRequest;
import br.edu.ufape.hvu.sfar.medico.dto.MedicoSfarResumoResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MedicoSfarService {

    private final MedicoLookupPort medicoLookupPort;
    private final KeycloakFarmaciaPort keycloakFarmaciaPort;

    @Transactional(readOnly = true)
    public List<MedicoSfarResumoResponse> listar(String termo) {
        String filtro = termo == null ? "" : termo.trim().toLowerCase();
        String filtroDigitos = filtro.replaceAll("\\D", "");

        return medicoLookupPort.listarEntidadesAtivas().stream()
                .filter(m -> filtro.isEmpty() || correspondeAoFiltro(m, filtro, filtroDigitos))
                .map(this::toResumo)
                .toList();
    }

    @Transactional
    public MedicoSfarResumoResponse cadastrar(CriarMedicoSfarRequest request) {
        String nome = request.nome().trim();
        String email = request.email().trim().toLowerCase();
        String cpf = request.cpf().trim();
        String telefone = request.telefone() == null || request.telefone().isBlank()
                ? null
                : request.telefone().trim();
        String crmv = request.crmv().trim().toUpperCase();

        if (medicoLookupPort.existeEmailEmUso(email)) {
            throw new DuplicateAccountException("médico", "e-mail");
        }
        if (medicoLookupPort.existeCpfEmUso(cpf)) {
            throw new DuplicateAccountException("médico", "CPF");
        }
        if (medicoLookupPort.existeCrmvEmUso(crmv)) {
            throw new DuplicateAccountException("médico", "CRMV");
        }

        String userId = keycloakFarmaciaPort.criarUsuarioMedico(cpf, email, request.senha());

        try {
            Medico medico = new Medico();
            medico.setNome(nome);
            medico.setEmail(email);
            medico.setCpf(cpf);
            medico.setTelefone(telefone);
            medico.setCrmv(crmv);
            medico.setUserId(userId);
            medico.setDeleted(false);

            Medico salvo = medicoLookupPort.salvar(medico);
            return toResumo(salvo);
        } catch (RuntimeException ex) {
            try {
                keycloakFarmaciaPort.excluirUsuario(userId);
            } catch (RuntimeException ignored) {
                // Evita mascarar a exceção original durante rollback compensatório
            }
            throw ex;
        }
    }

    @Transactional
    public void redefinirSenha(long id, String novaSenha) {
        Medico medico = medicoLookupPort.buscarEntidadePorId(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Médico"));

        if (medico.getUserId() == null || medico.getUserId().isBlank()) {
            throw new SfarDomainException("Médico não possui vínculo ativo no provedor de autenticação.");
        }

        keycloakFarmaciaPort.redefinirSenhaUsuario(medico.getUserId(), novaSenha);
    }

    private boolean correspondeAoFiltro(Medico m, String filtro, String filtroDigitos) {
        if (contem(m.getNome(), filtro) || contem(m.getEmail(), filtro) || contem(m.getCrmv(), filtro)) {
            return true;
        }
        if (contem(m.getCpf(), filtro)) {
            return true;
        }
        if (!filtroDigitos.isEmpty() && m.getCpf() != null) {
            return m.getCpf().replaceAll("\\D", "").contains(filtroDigitos);
        }
        return false;
    }

    private boolean contem(String valor, String filtro) {
        return valor != null && valor.toLowerCase().contains(filtro);
    }

    private MedicoSfarResumoResponse toResumo(Medico medico) {
        return new MedicoSfarResumoResponse(
                medico.getId(),
                medico.getNome(),
                medico.getEmail(),
                medico.getCpf(),
                medico.getTelefone(),
                medico.getCrmv()
        );
    }
}
