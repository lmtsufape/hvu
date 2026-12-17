package br.edu.ufape.hvu.sfar.configuracao.application;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.sfar.configuracao.domain.ConfiguracaoSfar;
import br.edu.ufape.hvu.sfar.configuracao.domain.ConfiguracaoSfarRepository;
import br.edu.ufape.hvu.sfar.configuracao.domain.FeriadoSfar;
import br.edu.ufape.hvu.sfar.configuracao.domain.FeriadoSfarRepository;
import br.edu.ufape.hvu.sfar.configuracao.dto.AtualizarConfiguracaoSfarRequest;
import br.edu.ufape.hvu.sfar.configuracao.dto.ConfiguracaoSfarResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.CriarFeriadoSfarRequest;
import br.edu.ufape.hvu.sfar.configuracao.dto.ExpedienteResumoResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.FeriadoSfarResponse;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.ExpedienteSfarPolicy;
import br.edu.ufape.hvu.sfar.shared.domain.FeriadoNacionalInfo;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosProvider;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosSnapshot;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ConfiguracaoSfarService implements SfarParametrosProvider {

    private final ConfiguracaoSfarRepository configuracaoRepository;
    private final FeriadoSfarRepository feriadoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final ConfiguracaoSfarMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public SfarParametrosSnapshot obterParametros() {
        return configuracaoRepository.findById(ConfiguracaoSfar.ID_UNICO)
                .map(ConfiguracaoSfar::toSnapshot)
                .orElseGet(SfarParametrosSnapshot::padrao);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFeriadoLocal(LocalDate data) {
        if (data == null) {
            return false;
        }
        return feriadoRepository.findAll().stream()
                .anyMatch(feriado -> feriado.correspondeAData(data));
    }

    @Transactional(readOnly = true)
    public ConfiguracaoSfarResponse buscarConfiguracao() {
        ConfiguracaoSfar entity = configuracaoRepository.findById(ConfiguracaoSfar.ID_UNICO)
                .orElseGet(ConfiguracaoSfar::criarPadrao);
        return mapper.toResponse(entity);
    }

    @Transactional(readOnly = true)
    public ExpedienteResumoResponse buscarResumoExpediente() {
        ConfiguracaoSfar entity = configuracaoRepository.findById(ConfiguracaoSfar.ID_UNICO)
                .orElseGet(ConfiguracaoSfar::criarPadrao);
        LocalDateTime agora = LocalDateTime.now();
        LocalDate hoje = agora.toLocalDate();
        LocalTime hora = agora.toLocalTime();
        ExpedienteSfarPolicy policy = new ExpedienteSfarPolicy(java.util.Set.of(), this);

        boolean fimDeSemana = hoje.getDayOfWeek() == DayOfWeek.SATURDAY || hoje.getDayOfWeek() == DayOfWeek.SUNDAY;
        String descricaoFeriadoHoje = buscarDescricaoFeriadoEm(hoje);
        boolean feriadoOuRecessoHoje = descricaoFeriadoHoje != null;
        boolean diaUtilHoje = !fimDeSemana && !feriadoOuRecessoHoje;
        boolean emExpedienteAgora = policy.estaNoExpediente(agora);
        LocalDateTime proximoInicio = emExpedienteAgora ? null : policy.proximoInicioExpediente(agora);

        String motivoForaExpediente = null;
        if (!emExpedienteAgora) {
            if (feriadoOuRecessoHoje) {
                motivoForaExpediente = "Hoje é feriado/recesso (" + descricaoFeriadoHoje + "). A farmácia não está em funcionamento.";
            } else if (fimDeSemana) {
                motivoForaExpediente = "Hoje não é dia útil de funcionamento da farmácia (segunda a sexta-feira).";
            } else if (hora.isAfter(entity.getFimManha()) && hora.isBefore(entity.getInicioTarde())) {
                motivoForaExpediente = "A farmácia está em intervalo de almoço ("
                        + entity.getFimManha() + " às " + entity.getInicioTarde() + ").";
            } else {
                motivoForaExpediente = "Fora do horário de expediente da farmácia ("
                        + entity.getInicioManha() + "–" + entity.getFimManha()
                        + " e " + entity.getInicioTarde() + "–" + entity.getFimTarde() + ").";
            }
        }

        return mapper.toExpedienteResumo(
                entity,
                emExpedienteAgora,
                diaUtilHoje,
                feriadoOuRecessoHoje,
                descricaoFeriadoHoje,
                motivoForaExpediente,
                proximoInicio
        );
    }

    private String buscarDescricaoFeriadoEm(LocalDate data) {
        for (FeriadoSfar feriado : feriadoRepository.findAllByOrderByDataAsc()) {
            if (feriado.correspondeAData(data)) {
                return feriado.getDescricao();
            }
        }
        for (FeriadoNacionalInfo nacional : ExpedienteSfarPolicy.listarFeriadosNacionais(data.getYear())) {
            if (nacional.data().equals(data)) {
                return nacional.descricao();
            }
        }
        return null;
    }

    @Transactional
    public ConfiguracaoSfarResponse atualizarConfiguracao(AtualizarConfiguracaoSfarRequest request, String userId) {
        Farmaceutico autor = buscarAutorOpcional(userId);
        ConfiguracaoSfar entity = configuracaoRepository.findById(ConfiguracaoSfar.ID_UNICO)
                .orElseGet(ConfiguracaoSfar::criarPadrao);

        entity.atualizar(
                request.inicioManha(),
                request.fimManha(),
                request.inicioTarde(),
                request.fimTarde(),
                request.janelaKitInicio(),
                request.janelaKitFim(),
                request.diasUteisRetirada(),
                request.diasUteisProrrogacaoRetirada(),
                request.horasUteisContingencia(),
                request.horasAntecedenciaKit(),
                request.diasUteisDevolucaoKit(),
                request.diasAlertaVencimento(),
                request.diasItemOcioso(),
                autor
        );

        ConfiguracaoSfar salvo = configuracaoRepository.save(entity);
        return mapper.toResponse(salvo);
    }

    @Transactional
    public ConfiguracaoSfarResponse restaurarPadroes(String userId) {
        Farmaceutico autor = buscarAutorOpcional(userId);
        ConfiguracaoSfar entity = configuracaoRepository.findById(ConfiguracaoSfar.ID_UNICO)
                .orElseGet(ConfiguracaoSfar::criarPadrao);
        entity.aplicarPadroes(autor);
        ConfiguracaoSfar salvo = configuracaoRepository.save(entity);
        return mapper.toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<FeriadoSfarResponse> listarFeriados(Integer anoConsulta) {
        int ano = anoConsulta != null && anoConsulta >= 2000 && anoConsulta <= 2100
                ? anoConsulta
                : LocalDate.now().getYear();

        List<FeriadoSfarResponse> resultado = new ArrayList<>();

        for (FeriadoSfar feriado : feriadoRepository.findAllByOrderByDataAsc()) {
            LocalDate fim = feriado.getDataFim() != null ? feriado.getDataFim() : feriado.getData();
            if (feriado.isRecorrenteAnual()
                    || feriado.getData().getYear() == ano
                    || fim.getYear() == ano
                    || (feriado.getData().getYear() < ano && fim.getYear() > ano)) {
                resultado.add(mapper.toFeriadoResponse(feriado));
            }
        }

        for (FeriadoNacionalInfo nacional : ExpedienteSfarPolicy.listarFeriadosNacionais(ano)) {
            resultado.add(new FeriadoSfarResponse(
                    null,
                    nacional.data(),
                    nacional.data(),
                    nacional.descricao(),
                    nacional.fixoAnual(),
                    true
            ));
        }

        resultado.sort(Comparator
                .comparing((FeriadoSfarResponse f) -> f.recorrenteAnual()
                        ? LocalDate.of(ano, f.data().getMonth(), Math.min(f.data().getDayOfMonth(),
                                LocalDate.of(ano, f.data().getMonth(), 1).lengthOfMonth()))
                        : f.data())
                .thenComparing(FeriadoSfarResponse::nacionalAutomatico));

        return resultado;
    }

    @Transactional
    public FeriadoSfarResponse cadastrarFeriado(CriarFeriadoSfarRequest request, String userId) {
        LocalDate fim = request.dataFim() != null ? request.dataFim() : request.data();
        if (fim.equals(request.data()) && feriadoRepository.existsByDataAndDataFim(request.data(), fim)) {
            throw new DuplicateAccountException("feriado", "data");
        }
        Farmaceutico autor = buscarAutorOpcional(userId);
        boolean recorrente = Boolean.TRUE.equals(request.recorrenteAnual());
        FeriadoSfar feriado = FeriadoSfar.criar(request.data(), fim, request.descricao(), recorrente, autor);
        return mapper.toFeriadoResponse(feriadoRepository.save(feriado));
    }

    @Transactional
    public FeriadoSfarResponse atualizarFeriado(long id, CriarFeriadoSfarRequest request, String userId) {
        buscarAutorOpcional(userId);
        FeriadoSfar existente = feriadoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Feriado"));
        LocalDate fim = request.dataFim() != null ? request.dataFim() : request.data();
        if (fim.equals(request.data()) && feriadoRepository.existsByDataAndDataFimAndIdNot(request.data(), fim, id)) {
            throw new DuplicateAccountException("feriado", "data");
        }
        existente.atualizar(request.data(), fim, request.descricao(), Boolean.TRUE.equals(request.recorrenteAnual()));
        return mapper.toFeriadoResponse(feriadoRepository.save(existente));
    }

    @Transactional
    public void removerFeriado(long id) {
        FeriadoSfar feriado = feriadoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Feriado"));
        feriadoRepository.delete(feriado);
    }

    private Farmaceutico buscarAutorOpcional(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        Farmaceutico farmaceutico = farmaceuticoRepository.findByUserId(userId).orElse(null);
        if (farmaceutico != null && (!farmaceutico.isAtivo() || Boolean.TRUE.equals(farmaceutico.getDeleted()))) {
            throw new ForbiddenOperationException("Sua conta de farmacêutico está inativa.");
        }
        return farmaceutico;
    }
}
