package br.edu.ufape.hvu.sfar.farmaceutico.application;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AtualizarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CompletarPrimeiroAcessoFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CriarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoPerfilResponse;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoResumoResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.integration.KeycloakFarmaciaPort;
import br.edu.ufape.hvu.sfar.shared.integration.UsuarioLookupPort;
import br.edu.ufape.hvu.sfar.shared.validation.SfarValidationUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FarmaceuticoService {

    private final FarmaceuticoRepository farmaceuticoRepository;
    private final FarmaceuticoMapper farmaceuticoMapper;
    private final KeycloakFarmaciaPort keycloakFarmaciaPort;
    private final UsuarioLookupPort usuarioLookupPort;

    @Transactional(readOnly = true)
    public FarmaceuticoPerfilResponse buscarMeuPerfil(String userId) {
        Farmaceutico farmaceutico = farmaceuticoRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmacêutico", "userId", userId));
        return farmaceuticoMapper.toPerfilResponse(farmaceutico);
    }

    @Transactional(readOnly = true)
    public FarmaceuticoPerfilResponse buscarPorId(long id) {
        Farmaceutico farmaceutico = farmaceuticoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Farmacêutico"));
        return farmaceuticoMapper.toPerfilResponse(farmaceutico);
    }

    @Transactional(readOnly = true)
    public List<FarmaceuticoResumoResponse> listarAtivos() {
        return farmaceuticoMapper.toResumoResponseList(
                farmaceuticoRepository.findByDeletedFalseOrderByNomeAscIdAsc()
        );
    }

    @Transactional
    public FarmaceuticoPerfilResponse cadastrar(CriarFarmaceuticoRequest request) {
        String crfNormalizado = FarmaceuticoMapper.normalizarCrf(request.crf());
        String emailNormalizado = FarmaceuticoMapper.normalizarEmail(request.email());
        String cpfNormalizado = request.cpf().trim();

        SfarValidationUtils.validarNomeCompleto(request.nome());
        SfarValidationUtils.validarEmailComDominio(emailNormalizado);
        SfarValidationUtils.validarTelefoneOpcional(request.telefone());
        SfarValidationUtils.validarCrf(crfNormalizado);

        if (farmaceuticoRepository.existsByCrf(crfNormalizado)) {
            throw new DuplicateAccountException("farmacêutico", "CRF");
        }
        if (farmaceuticoRepository.existsByEmailIgnoreCase(emailNormalizado)
                || usuarioLookupPort.existePorEmail(emailNormalizado)) {
            throw new DuplicateAccountException("usuário", "e-mail");
        }
        if (farmaceuticoRepository.existsByCpf(cpfNormalizado)
                || usuarioLookupPort.existePorCpf(cpfNormalizado)) {
            throw new DuplicateAccountException("usuário", "CPF");
        }

        String userId = keycloakFarmaciaPort.criarUsuarioFarmaceutico(
                cpfNormalizado,
                emailNormalizado,
                request.senha()
        );

        try {
            Farmaceutico novo = farmaceuticoMapper.toEntity(request, userId);
            Farmaceutico salvo = farmaceuticoRepository.save(novo);
            return farmaceuticoMapper.toPerfilResponse(salvo);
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
    public FarmaceuticoPerfilResponse atualizar(long id, AtualizarFarmaceuticoRequest request) {
        Farmaceutico existente = farmaceuticoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Farmacêutico"));

        String crfNormalizado = FarmaceuticoMapper.normalizarCrf(request.crf());
        String emailNormalizado = FarmaceuticoMapper.normalizarEmail(request.email());

        SfarValidationUtils.validarNomeCompleto(request.nome());
        SfarValidationUtils.validarEmailComDominio(emailNormalizado);
        SfarValidationUtils.validarTelefoneOpcional(request.telefone());
        SfarValidationUtils.validarCrf(crfNormalizado);

        if (farmaceuticoRepository.existsByCrfAndIdNot(crfNormalizado, id)) {
            throw new DuplicateAccountException("farmacêutico", "CRF");
        }
        if (farmaceuticoRepository.existsByEmailIgnoreCaseAndIdNot(emailNormalizado, id)
                || usuarioLookupPort.existePorEmailExcluindoId(emailNormalizado, id)) {
            throw new DuplicateAccountException("usuário", "e-mail");
        }

        String emailAnterior = existente.getEmail();
        farmaceuticoMapper.updateEntity(request, existente);
        Farmaceutico atualizado = farmaceuticoRepository.save(existente);

        if (existente.getUserId() != null && !emailNormalizado.equalsIgnoreCase(emailAnterior)) {
            keycloakFarmaciaPort.atualizarEmail(existente.getUserId(), emailNormalizado);
        }

        return farmaceuticoMapper.toPerfilResponse(atualizado);
    }

    @Transactional
    public FarmaceuticoPerfilResponse completarPrimeiroAcesso(
            String userId,
            String emailJwt,
            CompletarPrimeiroAcessoFarmaceuticoRequest request) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("Sessão de usuário inválida para completar o cadastro.");
        }
        if (farmaceuticoRepository.findByUserId(userId).isPresent()) {
            throw new DuplicateAccountException("farmacêutico", "usuário");
        }
        if (usuarioLookupPort.existePorUserId(userId)) {
            throw new DuplicateAccountException("usuário", "identificador de acesso em outro perfil do HVU");
        }

        String crfNormalizado = FarmaceuticoMapper.normalizarCrf(request.crf());
        String emailOrigem = (emailJwt != null && !emailJwt.isBlank()) ? emailJwt : request.email();
        String emailNormalizado = FarmaceuticoMapper.normalizarEmail(emailOrigem);
        String cpfNormalizado = request.cpf().trim();
        String telefone = request.telefone() == null ? null : request.telefone().trim();

        SfarValidationUtils.validarNomeCompleto(request.nome());
        SfarValidationUtils.validarEmailComDominio(emailNormalizado);
        SfarValidationUtils.validarTelefoneOpcional(telefone);
        SfarValidationUtils.validarCrf(crfNormalizado);

        if (farmaceuticoRepository.existsByCrf(crfNormalizado)) {
            throw new DuplicateAccountException("farmacêutico", "CRF");
        }
        if (farmaceuticoRepository.existsByEmailIgnoreCase(emailNormalizado)
                || usuarioLookupPort.existePorEmail(emailNormalizado)) {
            throw new DuplicateAccountException("usuário", "e-mail");
        }
        if (farmaceuticoRepository.existsByCpf(cpfNormalizado)
                || usuarioLookupPort.existePorCpf(cpfNormalizado)) {
            throw new DuplicateAccountException("usuário", "CPF");
        }

        Farmaceutico novo = new Farmaceutico();
        novo.setNome(request.nome().trim());
        novo.setEmail(emailNormalizado);
        novo.setCpf(cpfNormalizado);
        novo.setTelefone(telefone != null && telefone.isEmpty() ? null : telefone);
        novo.setCrf(crfNormalizado);
        novo.setUserId(userId);
        novo.setDeleted(false);
        novo.setAtivo(true);

        Farmaceutico salvo = farmaceuticoRepository.save(novo);
        return farmaceuticoMapper.toPerfilResponse(salvo);
    }

    @Transactional
    public FarmaceuticoPerfilResponse alterarStatus(long id, boolean ativo, String userIdSessao) {
        Farmaceutico existente = farmaceuticoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Farmacêutico"));

        if (!ativo) {
            if (userIdSessao != null && userIdSessao.equals(existente.getUserId())) {
                throw new SfarDomainException("Você não pode inativar o seu próprio usuário.");
            }
            List<Farmaceutico> ativos = farmaceuticoRepository.findAtivosWithLock();
            if (existente.isAtivo() && ativos.size() <= 1) {
                throw new SfarDomainException("Não é possível inativar o último farmacêutico ativo do sistema.");
            }
        }

        if (existente.getUserId() != null && !existente.getUserId().isBlank()) {
            keycloakFarmaciaPort.alterarStatusUsuario(existente.getUserId(), ativo);
        }

        existente.alterarStatusAtivo(ativo);
        Farmaceutico salvo = farmaceuticoRepository.save(existente);
        return farmaceuticoMapper.toPerfilResponse(salvo);
    }

    @Transactional
    public void redefinirSenha(long id, String novaSenha) {
        Farmaceutico existente = farmaceuticoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Farmacêutico"));

        if (existente.getUserId() == null || existente.getUserId().isBlank()) {
            throw new SfarDomainException("Farmacêutico não possui vínculo ativo no provedor de autenticação.");
        }

        keycloakFarmaciaPort.redefinirSenhaUsuario(existente.getUserId(), novaSenha);
    }
}
