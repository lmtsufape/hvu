package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import br.edu.ufape.hvu.model.Animal;
import br.edu.ufape.hvu.model.Medico;
import br.edu.ufape.hvu.model.Usuario;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sfar_solicitacao")
@Getter
@Setter
@NoArgsConstructor
public class Solicitacao {

    public static final int MAX_PRORROGACOES_RETIRADA = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_protocolo", nullable = false, unique = true, length = 40)
    private String numeroProtocolo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medico_id", nullable = false)
    private Medico medico;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmaceutico_id")
    private Farmaceutico farmaceutico;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "animal_id")
    private Animal animal;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", nullable = false, length = 40)
    private CategoriaSolicitacao categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private StatusSolicitacao status;

    @Column(name = "contingencia", nullable = false)
    private boolean contingencia;

    @Column(name = "justificativa_contingencia", columnDefinition = "TEXT")
    private String justificativaContingencia;

    @Column(name = "prazo_regularizacao_contingencia")
    private LocalDateTime prazoRegularizacaoContingencia;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();

    @Column(name = "data_procedimento")
    private LocalDateTime dataProcedimento;

    @Column(name = "prazo_montagem")
    private LocalDateTime prazoMontagem;

    @Column(name = "data_limite_retirada")
    private LocalDateTime dataLimiteRetirada;

    @Column(name = "data_limite_devolucao_kit")
    private LocalDateTime dataLimiteDevolucaoKit;

    @Column(name = "prorrogacoes_retirada", nullable = false)
    private int prorrogacoesRetirada;

    @Column(name = "justificativa_prorrogacao", length = 500)
    private String justificativaProrrogacao;

    @Column(name = "entregue_em")
    private LocalDateTime entregueEm;

    @Column(name = "confirmado_recebimento_em")
    private LocalDateTime confirmadoRecebimentoEm;

    @Column(name = "fora_expediente", nullable = false)
    private boolean foraExpediente;

    @Column(name = "justificativa_fora_expediente", length = 500)
    private String justificativaForaExpediente;

    @Column(name = "alerta_reserva_pessoal", nullable = false)
    private boolean alertaReservaPessoal;

    @Column(name = "justificativa_reserva_pessoal", length = 500)
    private String justificativaReservaPessoal;

    @Column(name = "observacoes_medico", columnDefinition = "TEXT")
    private String observacoesMedico;

    @Column(name = "observacoes_farmaceutico", columnDefinition = "TEXT")
    private String observacoesFarmaceutico;

    @Column(name = "motivo_cancelamento", length = 500)
    private String motivoCancelamento;

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ItemSolicitacao> itens = new ArrayList<>();

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataHora ASC, id ASC")
    private List<HistoricoSolicitacao> historico = new ArrayList<>();

    public static Solicitacao abrirGeral(
            String numeroProtocolo,
            Medico medico,
            Animal animal,
            String observacoesMedico,
            boolean foraExpediente,
            String justificativaForaExpediente,
            boolean alertaReservaPessoal,
            String justificativaReservaPessoal,
            LocalDateTime agora) {
        Solicitacao sol = new Solicitacao();
        sol.numeroProtocolo = numeroProtocolo;
        sol.medico = medico;
        sol.animal = animal;
        sol.categoria = CategoriaSolicitacao.GERAL;
        sol.status = StatusSolicitacao.ABERTA;
        sol.contingencia = false;
        sol.dataCriacao = agora;
        sol.foraExpediente = foraExpediente;
        sol.justificativaForaExpediente = normalizar(justificativaForaExpediente);
        sol.alertaReservaPessoal = alertaReservaPessoal;
        sol.justificativaReservaPessoal = normalizar(justificativaReservaPessoal);
        sol.observacoesMedico = normalizar(observacoesMedico);
        String msg = foraExpediente
                ? "Solicitação aberta fora do horário de expediente; será processada no próximo dia útil."
                : "Solicitação aberta pelo médico solicitante.";
        sol.registrarEvento(medico, null, StatusSolicitacao.ABERTA, msg, agora);
        return sol;
    }

    public void adicionarItem(ItemSolicitacao item) {
        item.setSolicitacao(this);
        this.itens.add(item);
    }

    public void iniciarAnalise(Farmaceutico responsavel, String observacoes, LocalDateTime agora) {
        if (this.status != StatusSolicitacao.ABERTA && this.status != StatusSolicitacao.EM_ANALISE) {
            throw new SfarDomainException(
                    "Somente solicitações abertas podem ser colocadas em análise (status atual: " + this.status + ").");
        }
        StatusSolicitacao anterior = this.status;
        this.farmaceutico = responsavel;
        this.status = StatusSolicitacao.EM_ANALISE;
        if (observacoes != null && !observacoes.isBlank()) {
            this.observacoesFarmaceutico = observacoes.trim();
        }
        String descricao = anterior == StatusSolicitacao.EM_ANALISE
                ? "Análise técnica atualizada pelo farmacêutico."
                : "Análise iniciada pelo farmacêutico.";
        registrarEvento(responsavel, anterior, StatusSolicitacao.EM_ANALISE, descricao, agora);
    }

    public void registrarDispensacaoELiberarRetirada(
            Farmaceutico responsavel,
            String observacoesFarmaceutico,
            LocalDateTime dataLimiteRetirada,
            LocalDateTime agora) {
        if (!this.status.isAnalisavelOuDispensavel()) {
            throw new SfarDomainException(
                    "A solicitação não pode ser dispensada no status atual (" + this.status + ").");
        }
        boolean algumDispensado = this.itens.stream().anyMatch(i -> i.getQuantidadeDispensada() > 0);
        if (!algumDispensado) {
            throw new SfarDomainException("Informe a dispensação de ao menos um item antes de liberar para retirada.");
        }
        boolean atendimentoTotal = this.itens.stream()
                .allMatch(i -> i.getQuantidadeDispensada() >= i.getQuantidadeSolicitada());

        StatusSolicitacao anterior = this.status;
        StatusSolicitacao novoStatus = atendimentoTotal
                ? StatusSolicitacao.DISPONIVEL_PARA_RETIRADA
                : StatusSolicitacao.ATENDIDA_PARCIALMENTE;

        this.farmaceutico = responsavel;
        this.status = novoStatus;
        if (observacoesFarmaceutico != null && !observacoesFarmaceutico.isBlank()) {
            this.observacoesFarmaceutico = observacoesFarmaceutico.trim();
        }
        if (this.dataLimiteRetirada == null) {
            this.dataLimiteRetirada = dataLimiteRetirada;
        }
        String descricao = atendimentoTotal
                ? "Materiais dispensados e liberados para retirada."
                : "Dispensação parcial realizada e liberada para retirada.";
        registrarEvento(responsavel, anterior, novoStatus, descricao, agora);
    }

    public void prorrogarRetirada(
            Farmaceutico responsavel,
            LocalDateTime novoLimite,
            String justificativa,
            LocalDateTime agora) {
        if (!this.status.isAguardandoRetirada()) {
            throw new SfarDomainException("Somente solicitações disponíveis para retirada podem ser prorrogadas.");
        }
        if (this.entregueEm != null) {
            throw new SfarDomainException("Não é possível prorrogar uma solicitação já entregue.");
        }
        if (this.prorrogacoesRetirada >= MAX_PRORROGACOES_RETIRADA) {
            throw new SfarDomainException("O prazo de retirada desta solicitação já foi prorrogado anteriormente.");
        }
        if (justificativa == null || justificativa.isBlank()) {
            throw new SfarDomainException("A justificativa é obrigatória para prorrogar o prazo de retirada.");
        }
        this.farmaceutico = responsavel;
        this.dataLimiteRetirada = novoLimite;
        this.prorrogacoesRetirada++;
        this.justificativaProrrogacao = justificativa.trim();
        registrarEvento(
                responsavel,
                this.status,
                this.status,
                "Prazo de retirada prorrogado por +4 dias úteis. Justificativa: " + justificativa.trim(),
                agora);
    }

    public void confirmarEntrega(Farmaceutico responsavel, String observacaoEntrega, LocalDateTime agora) {
        if (!this.status.isAguardandoRetirada()) {
            throw new SfarDomainException("Somente solicitações disponíveis para retirada podem ter entrega confirmada.");
        }
        if (this.entregueEm != null) {
            throw new SfarDomainException("A entrega desta solicitação já foi registrada pela farmácia.");
        }
        this.farmaceutico = responsavel;
        this.entregueEm = agora;
        String obs = normalizar(observacaoEntrega);
        String descricao = obs != null
                ? "Entrega registrada pela farmácia. Observação: " + obs
                : "Entrega registrada pela farmácia ao médico solicitante.";
        if (this.confirmadoRecebimentoEm != null) {
            StatusSolicitacao anterior = this.status;
            this.status = StatusSolicitacao.CONCLUIDA;
            registrarEvento(responsavel, anterior, StatusSolicitacao.CONCLUIDA, descricao, agora);
        } else {
            registrarEvento(responsavel, this.status, this.status, descricao, agora);
        }
    }

    public void confirmarRecebimento(Medico solicitante, String observacaoRecebimento, LocalDateTime agora) {
        if (!this.status.isAguardandoRetirada()) {
            throw new SfarDomainException("Somente solicitações disponíveis para retirada podem ter recebimento confirmado.");
        }
        if (this.confirmadoRecebimentoEm != null) {
            throw new SfarDomainException("O recebimento desta solicitação já foi confirmado.");
        }
        this.confirmadoRecebimentoEm = agora;
        if (this.entregueEm == null) {
            this.entregueEm = agora;
        }
        StatusSolicitacao anterior = this.status;
        this.status = StatusSolicitacao.CONCLUIDA;
        String obs = normalizar(observacaoRecebimento);
        String descricao = obs != null
                ? "Recebimento confirmado pelo médico solicitante. Observação: " + obs
                : "Recebimento confirmado pelo médico solicitante. Solicitação concluída.";
        registrarEvento(solicitante, anterior, StatusSolicitacao.CONCLUIDA, descricao, agora);
    }

    public void cancelarPeloMedico(Medico solicitante, String motivo, LocalDateTime agora) {
        if (!this.status.isCancelavelPeloMedico()) {
            throw new SfarDomainException(
                    "Não é possível cancelar esta solicitação após a dispensação. Procure a farmácia.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new SfarDomainException("Informe o motivo do cancelamento.");
        }
        StatusSolicitacao anterior = this.status;
        this.status = StatusSolicitacao.CANCELADA;
        this.motivoCancelamento = motivo.trim();
        registrarEvento(
                solicitante,
                anterior,
                StatusSolicitacao.CANCELADA,
                "Cancelada pelo médico solicitante. Motivo: " + motivo.trim(),
                agora);
    }

    public void cancelarPeloFarmaceutico(Farmaceutico responsavel, String motivo, boolean houveEstorno, LocalDateTime agora) {
        if (this.status.isTerminal()) {
            throw new SfarDomainException("A solicitação já está finalizada (" + this.status + ") e não pode ser cancelada.");
        }
        if (this.entregueEm != null) {
            throw new SfarDomainException("Não é possível cancelar uma solicitação cujos materiais já foram entregues.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new SfarDomainException("Informe o motivo do cancelamento.");
        }
        StatusSolicitacao anterior = this.status;
        this.farmaceutico = responsavel;
        this.status = StatusSolicitacao.CANCELADA;
        this.motivoCancelamento = motivo.trim();
        String sufixoEstorno = houveEstorno ? " Materiais dispensados estornados ao estoque." : "";
        registrarEvento(
                responsavel,
                anterior,
                StatusSolicitacao.CANCELADA,
                "Cancelada pelo farmacêutico. Motivo: " + motivo.trim() + "." + sufixoEstorno,
                agora);
    }

    public void marcarVencidaNaoRetirada(Usuario autorSistema, LocalDateTime agora) {
        if (!this.status.isAguardandoRetirada() || this.entregueEm != null) {
            return;
        }
        StatusSolicitacao anterior = this.status;
        this.status = StatusSolicitacao.VENCIDA_NAO_RETIRADA;
        this.motivoCancelamento = "Prazo limite de retirada expirado sem comparecimento.";
        registrarEvento(
                autorSistema,
                anterior,
                StatusSolicitacao.VENCIDA_NAO_RETIRADA,
                "Cancelada automaticamente por vencimento do prazo de retirada com retorno dos itens ao estoque.",
                agora);
    }

    public void registrarEvento(
            Usuario usuario,
            StatusSolicitacao statusAnterior,
            StatusSolicitacao statusNovo,
            String descricao,
            LocalDateTime dataHora) {
        HistoricoSolicitacao evento = HistoricoSolicitacao.criar(
                this, usuario, statusAnterior, statusNovo, descricao, dataHora);
        this.historico.add(evento);
    }

    private static String normalizar(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
