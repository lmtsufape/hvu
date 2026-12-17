package br.edu.ufape.hvu.sfar.estoque.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.sfar.estoque.domain.AcessoFisicoRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.AcessoFisicoSfar;
import br.edu.ufape.hvu.sfar.estoque.dto.AcessoFisicoResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarAcessoFisicoRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarSaidaAcessoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AcessoFisicoService {

    private final AcessoFisicoRepository acessoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final EstoqueMapper mapper;

    @Transactional(readOnly = true)
    public List<AcessoFisicoResumoResponse> listar(String termo, LocalDate dataInicio, LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new SfarDomainException("A data inicial não pode ser posterior à data final.");
        }
        String pattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;
        return acessoRepository.pesquisarResumo(pattern, inicio, fim);
    }

    @Transactional
    public AcessoFisicoResumoResponse registrarEntrada(
            RegistrarAcessoFisicoRequest request,
            String farmaceuticoUserId) {
        Farmaceutico farmaceutico = farmaceuticoRepository.findByUserId(farmaceuticoUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmacêutico", "userId", farmaceuticoUserId));
        if (!farmaceutico.isAtivo() || Boolean.TRUE.equals(farmaceutico.getDeleted())) {
            throw new ForbiddenOperationException("Sua conta de farmacêutico está inativa.");
        }

        AcessoFisicoSfar acesso = new AcessoFisicoSfar();
        acesso.setNomeVisitante(request.nomeVisitante().trim());
        acesso.setCpf(request.cpf().trim());
        acesso.setDataHoraEntrada(request.dataHoraEntrada() != null ? request.dataHoraEntrada() : LocalDateTime.now());
        acesso.setFinalidade(request.finalidade().trim());
        acesso.setAcompanhante(request.acompanhante().trim());
        acesso.setFarmaceutico(farmaceutico);
        acesso.setObservacao(request.observacao() == null || request.observacao().isBlank()
                ? null
                : request.observacao().trim());

        return mapper.toAcessoResumo(acessoRepository.save(acesso));
    }

    @Transactional
    public AcessoFisicoResumoResponse registrarSaida(Long id, RegistrarSaidaAcessoRequest request) {
        AcessoFisicoSfar acesso = acessoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Registro de Acesso Físico"));
        acesso.registrarSaida(request != null ? request.dataHoraSaida() : null);
        return mapper.toAcessoResumo(acessoRepository.save(acesso));
    }
}
