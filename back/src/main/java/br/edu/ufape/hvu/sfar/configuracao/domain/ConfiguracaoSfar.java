package br.edu.ufape.hvu.sfar.configuracao.domain;

import java.time.LocalDateTime;
import java.time.LocalTime;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.domain.SfarParametrosSnapshot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sfar_configuracao")
@Getter
@Setter
@NoArgsConstructor
public class ConfiguracaoSfar {

    public static final short ID_UNICO = 1;

    @Id
    @Column(name = "id")
    private Short id = ID_UNICO;

    @Column(name = "inicio_manha", nullable = false)
    private LocalTime inicioManha = LocalTime.of(7, 30);

    @Column(name = "fim_manha", nullable = false)
    private LocalTime fimManha = LocalTime.of(12, 0);

    @Column(name = "inicio_tarde", nullable = false)
    private LocalTime inicioTarde = LocalTime.of(13, 0);

    @Column(name = "fim_tarde", nullable = false)
    private LocalTime fimTarde = LocalTime.of(16, 30);

    @Column(name = "janela_kit_inicio", nullable = false)
    private LocalTime janelaKitInicio = LocalTime.of(8, 30);

    @Column(name = "janela_kit_fim", nullable = false)
    private LocalTime janelaKitFim = LocalTime.of(15, 0);

    @Column(name = "dias_uteis_retirada", nullable = false)
    private int diasUteisRetirada = 4;

    @Column(name = "dias_uteis_prorrogacao_retirada", nullable = false)
    private int diasUteisProrrogacaoRetirada = 4;

    @Column(name = "horas_uteis_contingencia", nullable = false)
    private int horasUteisContingencia = 48;

    @Column(name = "horas_antecedencia_kit", nullable = false)
    private int horasAntecedenciaKit = 24;

    @Column(name = "dias_uteis_devolucao_kit", nullable = false)
    private int diasUteisDevolucaoKit = 3;

    @Column(name = "dias_alerta_vencimento", nullable = false)
    private int diasAlertaVencimento = 60;

    @Column(name = "dias_item_ocioso", nullable = false)
    private int diasItemOcioso = 90;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atualizado_por_id")
    private Farmaceutico atualizadoPor;

    public static ConfiguracaoSfar criarPadrao() {
        ConfiguracaoSfar cfg = new ConfiguracaoSfar();
        cfg.setId(ID_UNICO);
        cfg.aplicarPadroes(null);
        return cfg;
    }

    public void atualizar(
            LocalTime inicioManha,
            LocalTime fimManha,
            LocalTime inicioTarde,
            LocalTime fimTarde,
            LocalTime janelaKitInicio,
            LocalTime janelaKitFim,
            int diasUteisRetirada,
            int diasUteisProrrogacaoRetirada,
            int horasUteisContingencia,
            int horasAntecedenciaKit,
            int diasUteisDevolucaoKit,
            int diasAlertaVencimento,
            int diasItemOcioso,
            Farmaceutico autor) {
        validarHorarios(inicioManha, fimManha, inicioTarde, fimTarde, janelaKitInicio, janelaKitFim);
        validarFaixas(
                diasUteisRetirada,
                diasUteisProrrogacaoRetirada,
                horasUteisContingencia,
                horasAntecedenciaKit,
                diasUteisDevolucaoKit,
                diasAlertaVencimento,
                diasItemOcioso);

        this.inicioManha = inicioManha;
        this.fimManha = fimManha;
        this.inicioTarde = inicioTarde;
        this.fimTarde = fimTarde;
        this.janelaKitInicio = janelaKitInicio;
        this.janelaKitFim = janelaKitFim;
        this.diasUteisRetirada = diasUteisRetirada;
        this.diasUteisProrrogacaoRetirada = diasUteisProrrogacaoRetirada;
        this.horasUteisContingencia = horasUteisContingencia;
        this.horasAntecedenciaKit = horasAntecedenciaKit;
        this.diasUteisDevolucaoKit = diasUteisDevolucaoKit;
        this.diasAlertaVencimento = diasAlertaVencimento;
        this.diasItemOcioso = diasItemOcioso;
        this.atualizadoPor = autor;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void aplicarPadroes(Farmaceutico autor) {
        SfarParametrosSnapshot p = SfarParametrosSnapshot.padrao();
        atualizar(
                p.inicioManha(),
                p.fimManha(),
                p.inicioTarde(),
                p.fimTarde(),
                p.janelaKitInicio(),
                p.janelaKitFim(),
                p.diasUteisRetirada(),
                p.diasUteisProrrogacaoRetirada(),
                p.horasUteisContingencia(),
                p.horasAntecedenciaKit(),
                p.diasUteisDevolucaoKit(),
                p.diasAlertaVencimento(),
                p.diasItemOcioso(),
                autor);
    }

    public SfarParametrosSnapshot toSnapshot() {
        return new SfarParametrosSnapshot(
                inicioManha,
                fimManha,
                inicioTarde,
                fimTarde,
                janelaKitInicio,
                janelaKitFim,
                diasUteisRetirada,
                diasUteisProrrogacaoRetirada,
                horasUteisContingencia,
                horasAntecedenciaKit,
                diasUteisDevolucaoKit,
                diasAlertaVencimento,
                diasItemOcioso);
    }

    private void validarHorarios(
            LocalTime inicioManha,
            LocalTime fimManha,
            LocalTime inicioTarde,
            LocalTime fimTarde,
            LocalTime janelaKitInicio,
            LocalTime janelaKitFim) {
        if (inicioManha == null || fimManha == null || inicioTarde == null || fimTarde == null
                || janelaKitInicio == null || janelaKitFim == null) {
            throw new SfarDomainException("Todos os horários de expediente e janela de kit são obrigatórios.");
        }
        if (!inicioManha.isBefore(fimManha)) {
            throw new SfarDomainException("O início do turno da manhã deve ser anterior ao término da manhã.");
        }
        if (fimManha.isAfter(inicioTarde)) {
            throw new SfarDomainException("O início do turno da tarde não pode ser anterior ao término da manhã.");
        }
        if (!inicioTarde.isBefore(fimTarde)) {
            throw new SfarDomainException("O início do turno da tarde deve ser anterior ao término da tarde.");
        }
        if (!janelaKitInicio.isBefore(janelaKitFim)) {
            throw new SfarDomainException("O início da janela de montagem de kit deve ser anterior ao término.");
        }
        if (janelaKitInicio.isBefore(inicioManha) || janelaKitFim.isAfter(fimTarde)) {
            throw new SfarDomainException(
                    "A janela de montagem de kits cirúrgicos deve estar contida dentro do horário de expediente.");
        }
    }

    private void validarFaixas(
            int diasUteisRetirada,
            int diasUteisProrrogacaoRetirada,
            int horasUteisContingencia,
            int horasAntecedenciaKit,
            int diasUteisDevolucaoKit,
            int diasAlertaVencimento,
            int diasItemOcioso) {
        if (diasUteisRetirada < 1 || diasUteisRetirada > 30) {
            throw new SfarDomainException("O prazo de retirada deve ficar entre 1 e 30 dias úteis.");
        }
        if (diasUteisProrrogacaoRetirada < 1 || diasUteisProrrogacaoRetirada > 30) {
            throw new SfarDomainException("A prorrogação de retirada deve ficar entre 1 e 30 dias úteis.");
        }
        if (horasUteisContingencia < 12 || horasUteisContingencia > 240) {
            throw new SfarDomainException("O prazo de regularização de contingência deve ficar entre 12 e 240 horas úteis.");
        }
        if (horasAntecedenciaKit < 1 || horasAntecedenciaKit > 168) {
            throw new SfarDomainException("A antecedência mínima de kit cirúrgico deve ficar entre 1 e 168 horas.");
        }
        if (diasUteisDevolucaoKit < 1 || diasUteisDevolucaoKit > 30) {
            throw new SfarDomainException("O prazo excepcional de devolução de kit deve ficar entre 1 e 30 dias úteis.");
        }
        if (diasAlertaVencimento < 7 || diasAlertaVencimento > 365) {
            throw new SfarDomainException("A janela de alerta de vencimento deve ficar entre 7 e 365 dias.");
        }
        if (diasItemOcioso < 15 || diasItemOcioso > 730) {
            throw new SfarDomainException("O período para item ocioso deve ficar entre 15 e 730 dias.");
        }
    }
}
