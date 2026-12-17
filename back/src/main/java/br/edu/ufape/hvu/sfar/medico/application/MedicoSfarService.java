package br.edu.ufape.hvu.sfar.medico.application;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.sfar.medico.domain.PerfilSolicitanteSfar;
import br.edu.ufape.hvu.sfar.medico.domain.PerfilSolicitanteSfarRepository;
import br.edu.ufape.hvu.sfar.medico.dto.CriarMedicoSfarRequest;
import br.edu.ufape.hvu.sfar.medico.dto.MedicoSfarResumoResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import br.edu.ufape.hvu.sfar.shared.integration.UsuarioLookupPort;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MedicoSfarService {

    private final MedicoLookupPort medicoLookupPort;
    private final KeycloakFarmaciaPort keycloakFarmaciaPort;
    private final PerfilSolicitanteSfarRepository perfilSolicitanteRepository;
    private final UsuarioLookupPort usuarioLookupPort;

    @Transactional(readOnly = true)
    public List<MedicoSfarResumoResponse> listar(String termo) {
        String filtro = termo == null ? "" : termo.trim().toLowerCase();
        String filtroDigitos = filtro.replaceAll("\\D", "");

        Map<Long, Boolean> escoposPorMedico = perfilSolicitanteRepository.findAll().stream()
                .collect(Collectors.toMap(
                        PerfilSolicitanteSfar::getMedicoId,
                        PerfilSolicitanteSfar::isSomenteFarmacia,
                        (a, b) -> b));

        return medicoLookupPort.listarEntidadesAtivas().stream()
                .filter(m -> filtro.isEmpty() || correspondeAoFiltro(m, filtro, filtroDigitos))
                .map(m -> toResumo(m, escoposPorMedico.getOrDefault(m.getId(), false)))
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
        String crmv = request.crmv() == null || request.crmv().isBlank()
                ? null
                : request.crmv().trim().toUpperCase();

        if (medicoLookupPort.existeEmailEmUso(email) || usuarioLookupPort.existePorEmail(email)) {
            throw new DuplicateAccountException("usuário", "e-mail");
        }
        if (medicoLookupPort.existeCpfEmUso(cpf) || usuarioLookupPort.existePorCpf(cpf)) {
            throw new DuplicateAccountException("usuário", "CPF");
        }
        if (crmv != null && medicoLookupPort.existeCrmvEmUso(crmv)) {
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
            boolean somenteFarmacia = Boolean.TRUE.equals(request.somenteFarmacia());
            perfilSolicitanteRepository.save(PerfilSolicitanteSfar.criar(salvo.getId(), somenteFarmacia));
            return toResumo(salvo, somenteFarmacia);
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
    public MedicoSfarResumoResponse alterarEscopoAcesso(long id, boolean somenteFarmacia) {
        Medico medico = medicoLookupPort.buscarEntidadePorId(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Médico"));

        PerfilSolicitanteSfar perfil = perfilSolicitanteRepository.findById(medico.getId())
                .map(p -> {
                    p.atualizarEscopo(somenteFarmacia);
                    return p;
                })
                .orElseGet(() -> PerfilSolicitanteSfar.criar(medico.getId(), somenteFarmacia));

        perfilSolicitanteRepository.save(perfil);
        return toResumo(medico, somenteFarmacia);
    }

    @Transactional(readOnly = true)
    public boolean isSomenteFarmaciaPorUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return false;
        }
        return medicoLookupPort.buscarEntidadePorUserId(userId)
                .flatMap(m -> perfilSolicitanteRepository.findById(m.getId()))
                .map(PerfilSolicitanteSfar::isSomenteFarmacia)
                .orElse(false);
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

    private MedicoSfarResumoResponse toResumo(Medico medico, boolean somenteFarmacia) {
        return new MedicoSfarResumoResponse(
                medico.getId(),
                medico.getNome(),
                medico.getEmail(),
                medico.getCpf(),
                medico.getTelefone(),
                medico.getCrmv(),
                somenteFarmacia
        );
    }
}
