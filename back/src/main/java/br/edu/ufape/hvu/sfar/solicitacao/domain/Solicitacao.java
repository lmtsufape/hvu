package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.math.BigDecimal;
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

    @Column(name = "motivo_contingencia", length = 120)
    private String motivoContingencia;

    @Column(name = "contingencia_regularizada", nullable = false)
    private boolean contingenciaRegularizada;

    @Column(name = "contingencia_regularizada_em")
    private LocalDateTime contingenciaRegularizadaEm;

    @Column(name = "observacao_regularizacao", columnDefinition = "TEXT")
    private String observacaoRegularizacao;

    @Column(name = "urgencia_kit", nullable = false)
    private boolean urgenciaKit;

    @Column(name = "justificativa_urgencia_kit", length = 500)
    private String justificativaUrgenciaKit;

    @Column(name = "urgencia_kit_autorizada", nullable = false)
    private boolean urgenciaKitAutorizada;

    @Column(name = "justificativa_devolucao_excepcional", length = 500)
    private String justificativaDevolucaoExcepcional;

    @Column(name = "data_devolucao_medico")
    private LocalDateTime dataDevolucaoMedico;

    @Column(name = "tipo_devolucao", length = 40)
    private String tipoDevolucao;

    @Column(name = "motivo_devolucao", length = 500)
    private String motivoDevolucao;

    @Column(name = "observacoes_devolucao", columnDefinition = "TEXT")
    private String observacoesDevolucao;

    @Column(name = "setor", length = 120)
    private String setor;

    @Column(name = "paciente_avulso", length = 180)
    private String pacienteAvulso;

    @Column(name = "paciente_avulso_dados", columnDefinition = "TEXT")
    private String pacienteAvulsoDados;

    @Column(name = "data_hora_ocorrencia")
    private LocalDateTime dataHoraOcorrencia;

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ItemSolicitacao> itens = new ArrayList<>();

    @OneToMany(mappedBy = "solicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataHora ASC, id ASC")
    private List<HistoricoSolicitacao> historico = new ArrayList<>();

    public void definirSetor(String setor) {
        this.setor = normalizar(setor);
    }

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

    public static Solicitacao abrirControlados(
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
        sol.categoria = CategoriaSolicitacao.MEDICAMENTOS_CONTROLADOS;
        sol.status = StatusSolicitacao.ABERTA;
        sol.contingencia = false;
        sol.dataCriacao = agora;
        sol.foraExpediente = foraExpediente;
        sol.justificativaForaExpediente = normalizar(justificativaForaExpediente);
        sol.alertaReservaPessoal = alertaReservaPessoal;
        sol.justificativaReservaPessoal = normalizar(justificativaReservaPessoal);
        sol.observacoesMedico = normalizar(observacoesMedico);
        String msg = foraExpediente
                ? "Requisição de medicamentos controlados aberta fora do expediente; será processada no próximo dia útil."
                : "Requisição de medicamentos controlados aberta pelo médico solicitante.";
        sol.registrarEvento(medico, null, StatusSolicitacao.ABERTA, msg, agora);
        return sol;
    }

    public static Solicitacao abrirContingencia(
            String numeroProtocolo,
            Medico medico,
            Animal animal,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            LocalDateTime prazoRegularizacao,
            String observacoesMedico,
            boolean foraExpediente,
            LocalDateTime agora) {
        return abrirContingencia(
                numeroProtocolo,
                medico,
                animal,
                categoria,
                motivoContingencia,
                justificativaContingencia,
                prazoRegularizacao,
                observacoesMedico,
                foraExpediente,
                agora,
                medico,
                null);
    }

    public static Solicitacao abrirContingencia(
            String numeroProtocolo,
            Medico medico,
            Animal animal,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            LocalDateTime prazoRegularizacao,
            String observacoesMedico,
            boolean foraExpediente,
            LocalDateTime agora,
            Usuario autorRegistro,
            Farmaceutico farmaceuticoResponsavel) {
        return abrirContingencia(
                numeroProtocolo,
                medico,
                animal,
                categoria,
                motivoContingencia,
                justificativaContingencia,
                prazoRegularizacao,
                observacoesMedico,
                foraExpediente,
                agora,
                agora,
                autorRegistro,
                farmaceuticoResponsavel);
    }

    public static Solicitacao abrirContingencia(
            String numeroProtocolo,
            Medico medico,
            Animal animal,
            CategoriaSolicitacao categoria,
            String motivoContingencia,
            String justificativaContingencia,
            LocalDateTime prazoRegularizacao,
            String observacoesMedico,
            boolean foraExpediente,
            LocalDateTime agora,
            LocalDateTime dataHoraOcorrencia,
            Usuario autorRegistro,
            Farmaceutico farmaceuticoResponsavel) {
        if (motivoContingencia == null || motivoContingencia.isBlank()) {
            throw new SfarDomainException("Informe o motivo da solicitação em contingência.");
        }
        if (justificativaContingencia == null || justificativaContingencia.isBlank()) {
            throw new SfarDomainException("A justificativa detalhada é obrigatória para solicitações em contingência.");
        }
        LocalDateTime ocorrencia = dataHoraOcorrencia != null ? dataHoraOcorrencia : agora;
        Solicitacao sol = new Solicitacao();
        sol.numeroProtocolo = numeroProtocolo;
        sol.medico = medico;
        sol.farmaceutico = farmaceuticoResponsavel;
        sol.animal = animal;
        sol.categoria = categoria != null ? categoria : CategoriaSolicitacao.GERAL;
        sol.status = StatusSolicitacao.CONCLUIDA;
        sol.contingencia = true;
        sol.motivoContingencia = motivoContingencia.trim();
        sol.justificativaContingencia = justificativaContingencia.trim();
        sol.prazoRegularizacaoContingencia = prazoRegularizacao;
        sol.dataCriacao = agora;
        sol.dataHoraOcorrencia = ocorrencia;
        sol.entregueEm = ocorrencia;
        sol.confirmadoRecebimentoEm = ocorrencia;
        sol.foraExpediente = foraExpediente;
        sol.observacoesMedico = normalizar(observacoesMedico);

        boolean comprovadaNaOrigem = farmaceuticoResponsavel != null;
        sol.contingenciaRegularizada = comprovadaNaOrigem;
        if (comprovadaNaOrigem) {
            sol.contingenciaRegularizadaEm = agora;
            sol.observacaoRegularizacao = "Registro retroativo e comprovação realizados pela farmácia.";
        }

        String descricao = comprovadaNaOrigem
                ? "Contingência retroativa registrada e comprovada pela farmácia para Dr(a). " + medico.getNome()
                        + " (" + motivoContingencia.trim() + ")."
                : "Contingência retroativa registrada pelo médico (" + motivoContingencia.trim()
                        + "). Aguarda comprovação pela farmácia.";
        sol.registrarEvento(
                autorRegistro != null ? autorRegistro : medico,
                null,
                StatusSolicitacao.CONCLUIDA,
                descricao,
                agora);
        return sol;
    }

    public static Solicitacao abrirKitCirurgico(
            String numeroProtocolo,
            Medico medico,
            Animal animal,
            LocalDateTime dataProcedimento,
            LocalDateTime prazoMontagem,
            boolean urgenciaKit,
            String justificativaUrgenciaKit,
            String observacoesMedico,
            boolean foraExpediente,
            LocalDateTime agora) {
        if (dataProcedimento == null) {
            throw new SfarDomainException("Informe a data e o horário do procedimento cirúrgico.");
        }
        if (urgenciaKit && (justificativaUrgenciaKit == null || justificativaUrgenciaKit.isBlank())) {
            throw new SfarDomainException("Informe a justificativa de urgência para kit com antecedência inferior a 24 horas.");
        }
        Solicitacao sol = new Solicitacao();
        sol.numeroProtocolo = numeroProtocolo;
        sol.medico = medico;
        sol.animal = animal;
        sol.categoria = CategoriaSolicitacao.KIT_CIRURGICO;
        sol.status = StatusSolicitacao.ABERTA;
        sol.contingencia = false;
        sol.dataCriacao = agora;
        sol.dataProcedimento = dataProcedimento;
        sol.prazoMontagem = prazoMontagem;
        sol.urgenciaKit = urgenciaKit;
        sol.justificativaUrgenciaKit = normalizar(justificativaUrgenciaKit);
        sol.urgenciaKitAutorizada = false;
        sol.foraExpediente = foraExpediente;
        sol.observacoesMedico = normalizar(observacoesMedico);
        String msg = urgenciaKit
                ? "Solicitação de kit cirúrgico em urgência (<24h) aberta pelo médico; aguarda autorização da farmácia."
                : "Solicitação de kit cirúrgico aberta pelo médico solicitante.";
        sol.registrarEvento(medico, null, StatusSolicitacao.ABERTA, msg, agora);
        return sol;
    }

    public void autorizarUrgenciaKit(Farmaceutico responsavel, String observacao, LocalDateTime agora) {
        if (this.categoria != CategoriaSolicitacao.KIT_CIRURGICO || !this.urgenciaKit) {
            throw new SfarDomainException("Esta solicitação não é um kit cirúrgico em urgência.");
        }
        if (this.status == StatusSolicitacao.ABERTA) {
            throw new SfarDomainException("Inicie a análise técnica da solicitação antes de autorizar a urgência do kit.");
        }
        if (this.urgenciaKitAutorizada) {
            return;
        }
        this.farmaceutico = responsavel;
        this.urgenciaKitAutorizada = true;
        String obs = normalizar(observacao);
        registrarEvento(
                responsavel,
                this.status,
                this.status,
                obs != null
                        ? "Urgência do kit cirúrgico autorizada pela farmácia. Observação: " + obs
                        : "Urgência do kit cirúrgico autorizada pela farmácia.",
                agora);
    }

    public void regularizarContingencia(Usuario responsavel, String observacao, LocalDateTime agora) {
        if (!this.contingencia) {
            throw new SfarDomainException("Esta solicitação não foi aberta em regime de contingência.");
        }
        if (this.contingenciaRegularizada) {
            throw new SfarDomainException("Esta solicitação em contingência já foi comprovada pela farmácia.");
        }
        if (this.status == StatusSolicitacao.CANCELADA || this.status == StatusSolicitacao.VENCIDA_NAO_RETIRADA) {
            throw new SfarDomainException("Não é possível comprovar uma solicitação cancelada ou vencida.");
        }
        String obs = normalizar(observacao);
        if (obs == null) {
            throw new SfarDomainException("Informe a observação ou os dados de comprovação da contingência.");
        }
        if (responsavel instanceof Farmaceutico farm) {
            this.farmaceutico = farm;
        }
        this.contingenciaRegularizada = true;
        this.contingenciaRegularizadaEm = agora;
        this.observacaoRegularizacao = obs;
        registrarEvento(
                responsavel,
                this.status,
                this.status,
                "Contingência comprovada pela farmácia. Registro: " + obs,
                agora);
    }

    public void prorrogarDevolucaoKit(
            Farmaceutico responsavel,
            LocalDateTime novoLimiteDevolucao,
            String justificativa,
            LocalDateTime agora) {
        if (this.categoria != CategoriaSolicitacao.KIT_CIRURGICO) {
            throw new SfarDomainException("A prorrogação de devolução aplica-se somente a kits cirúrgicos.");
        }
        if (this.status != StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT) {
            throw new SfarDomainException("Somente kits aguardando devolução podem receber prazo excepcional.");
        }
        String just = normalizar(justificativa);
        if (just == null) {
            throw new SfarDomainException("Informe a justificativa para estender o prazo de devolução do kit.");
        }
        this.farmaceutico = responsavel;
        this.dataLimiteDevolucaoKit = novoLimiteDevolucao;
        this.justificativaDevolucaoExcepcional = just;
        registrarEvento(
                responsavel,
                this.status,
                this.status,
                "Prazo excepcional de devolução do kit concedido (até 3 dias úteis). Justificativa: " + just,
                agora);
    }

    public void registrarDevolucaoPeloMedico(
            Medico solicitante,
            String tipoDevolucao,
            String motivoDevolucao,
            String observacoesDevolucao,
            LocalDateTime agora) {
        boolean elegivelKit = this.categoria == CategoriaSolicitacao.KIT_CIRURGICO
                && this.status == StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT;
        boolean elegivelEntregue = this.categoria != CategoriaSolicitacao.KIT_CIRURGICO
                && this.entregueEm != null
                && this.status == StatusSolicitacao.CONCLUIDA;
        if (!elegivelKit && !elegivelEntregue) {
            throw new SfarDomainException("Esta solicitação não está elegível para registro de devolução.");
        }
        String motivo = normalizar(motivoDevolucao);
        if (motivo == null) {
            throw new SfarDomainException("Informe o motivo da devolução.");
        }
        StatusSolicitacao anterior = this.status;
        this.dataDevolucaoMedico = agora;
        if (this.confirmadoRecebimentoEm == null) {
            this.confirmadoRecebimentoEm = agora;
        }
        this.tipoDevolucao = normalizar(tipoDevolucao) != null ? tipoDevolucao.trim() : "DEVOLUCAO_MATERIAIS";
        this.motivoDevolucao = motivo;
        this.observacoesDevolucao = normalizar(observacoesDevolucao);
        this.status = StatusSolicitacao.CONFERENCIA_KIT;
        registrarEvento(
                solicitante,
                anterior,
                StatusSolicitacao.CONFERENCIA_KIT,
                "Devolução registrada pelo médico para conferência da farmácia. Motivo: " + motivo,
                agora);
    }

    public void concluirConferenciaDevolucao(
            Farmaceutico responsavel,
            String observacoesFarmaceutico,
            boolean regularizadoNoPrazo,
            LocalDateTime agora) {
        if (this.status != StatusSolicitacao.CONFERENCIA_KIT && this.status != StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT) {
            throw new SfarDomainException("A solicitação não está aguardando conferência de devolução.");
        }
        StatusSolicitacao anterior = this.status;
        this.farmaceutico = responsavel;
        this.status = StatusSolicitacao.CONCLUIDA;
        if (observacoesFarmaceutico != null && !observacoesFarmaceutico.isBlank()) {
            this.observacoesFarmaceutico = observacoesFarmaceutico.trim();
        }
        String prazoTexto = regularizadoNoPrazo ? "no prazo" : "fora do prazo";
        registrarEvento(
                responsavel,
                anterior,
                StatusSolicitacao.CONCLUIDA,
                "Conferência de devolução concluída pela farmácia (" + prazoTexto + ").",
                agora);
    }

    public void adicionarItem(ItemSolicitacao item) {
        item.setSolicitacao(this);
        this.itens.add(item);
    }

    public void iniciarAnalise(Farmaceutico responsavel, String observacoes, LocalDateTime agora) {
        if (this.contingencia) {
            throw new SfarDomainException("Solicitações em contingência são registradas como concluídas e não passam por análise.");
        }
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
        if (this.contingencia) {
            throw new SfarDomainException(
                    "Solicitações em contingência são registradas como concluídas e não passam por disponibilização para retirada.");
        }
        if (this.status == StatusSolicitacao.ABERTA) {
            throw new SfarDomainException(
                    "Inicie a análise técnica da solicitação antes de dispensar e disponibilizar para retirada.");
        }
        if (this.status.isAguardandoRetirada()) {
            throw new SfarDomainException(
                    "Esta solicitação já foi disponibilizada para retirada e não permite nova dispensação.");
        }
        if (this.status != StatusSolicitacao.EM_ANALISE) {
            throw new SfarDomainException(
                    "A solicitação não pode ser dispensada no status atual (" + this.status + ").");
        }
        boolean algumDispensado = this.itens.stream()
                .anyMatch(i -> i.getQuantidadeDispensada() != null
                        && i.getQuantidadeDispensada().compareTo(BigDecimal.ZERO) > 0);
        if (!algumDispensado) {
            throw new SfarDomainException("Informe a dispensação de ao menos um item antes de liberar para retirada.");
        }
        boolean atendimentoTotal = this.itens.stream()
                .allMatch(i -> i.getQuantidadeDispensada() != null
                        && i.getQuantidadeSolicitada() != null
                        && i.getQuantidadeDispensada().compareTo(i.getQuantidadeSolicitada()) >= 0);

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
        confirmarEntrega(responsavel, observacaoEntrega, agora, null);
    }

    public void confirmarEntrega(
            Farmaceutico responsavel,
            String observacaoEntrega,
            LocalDateTime agora,
            LocalDateTime limiteDevolucaoKitCalculado) {
        if (!this.status.isAguardandoRetirada()) {
            throw new SfarDomainException("Somente solicitações disponíveis para retirada podem ter entrega confirmada.");
        }
        if (this.entregueEm != null) {
            throw new SfarDomainException("A entrega desta solicitação já foi registrada pela farmácia.");
        }
        this.farmaceutico = responsavel;
        this.entregueEm = agora;
        StatusSolicitacao anterior = this.status;
        StatusSolicitacao destino = resolverStatusAposEntregaERecebimento(agora, limiteDevolucaoKitCalculado);
        this.status = destino;
        String obs = normalizar(observacaoEntrega);
        String sufixo = destino == StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT
                ? " Kit entregue; aguardando devolução pós-procedimento para conferência."
                : " Solicitação concluída.";
        String descricao = obs != null
                ? "Entrega registrada pela farmácia. Observação: " + obs + "." + sufixo
                : "Entrega registrada pela farmácia ao médico solicitante." + sufixo;
        registrarEvento(responsavel, anterior, destino, descricao, agora);
    }

    public void confirmarRecebimento(Medico solicitante, String observacaoRecebimento, LocalDateTime agora) {
        confirmarRecebimento(solicitante, observacaoRecebimento, agora, null);
    }

    public void confirmarRecebimento(
            Medico solicitante,
            String observacaoRecebimento,
            LocalDateTime agora,
            LocalDateTime limiteDevolucaoKitCalculado) {
        if (this.confirmadoRecebimentoEm != null) {
            throw new SfarDomainException("O recebimento desta solicitação já foi confirmado.");
        }
        boolean entreguePelaFarmacia = this.entregueEm != null
                && (this.status == StatusSolicitacao.CONCLUIDA
                        || this.status == StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT
                        || this.status == StatusSolicitacao.CONFERENCIA_KIT);
        if (!this.status.isAguardandoRetirada() && !entreguePelaFarmacia) {
            throw new SfarDomainException("Somente solicitações disponíveis para retirada ou já entregues pela farmácia podem ter recebimento confirmado.");
        }
        this.confirmadoRecebimentoEm = agora;
        StatusSolicitacao anterior = this.status;
        StatusSolicitacao destino = this.status;
        if (this.entregueEm == null) {
            this.entregueEm = agora;
        }
        if (this.status.isAguardandoRetirada()) {
            destino = resolverStatusAposEntregaERecebimento(agora, limiteDevolucaoKitCalculado);
            this.status = destino;
        }
        String obs = normalizar(observacaoRecebimento);
        String sufixo = destino == StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT
                ? " Kit retirado; aguardando devolução pós-procedimento para conferência."
                : " Solicitação concluída.";
        String descricao = obs != null
                ? "Recebimento confirmado pelo médico solicitante. Observação: " + obs + "." + sufixo
                : "Recebimento confirmado pelo médico solicitante." + sufixo;
        registrarEvento(solicitante, anterior, destino, descricao, agora);
    }

    private StatusSolicitacao resolverStatusAposEntregaERecebimento(
            LocalDateTime agora,
            LocalDateTime limiteDevolucaoKitCalculado) {
        if (this.categoria == CategoriaSolicitacao.KIT_CIRURGICO) {
            if (this.dataLimiteDevolucaoKit == null) {
                if (limiteDevolucaoKitCalculado != null) {
                    this.dataLimiteDevolucaoKit = limiteDevolucaoKitCalculado;
                } else {
                    LocalDateTime referencia = (this.dataProcedimento != null && this.dataProcedimento.isAfter(agora))
                            ? this.dataProcedimento
                            : agora;
                    this.dataLimiteDevolucaoKit = referencia.toLocalDate().atTime(16, 30);
                }
            }
            return StatusSolicitacao.AGUARDANDO_DEVOLUCAO_KIT;
        }
        return StatusSolicitacao.CONCLUIDA;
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

    public void definirPacienteAvulso(String valor) {
        if (this.animal != null) {
            this.pacienteAvulso = null;
            this.pacienteAvulsoDados = null;
            return;
        }
        this.pacienteAvulso = normalizar(valor);
    }

    public void definirPacienteAvulsoDados(String json, String resumoTexto) {
        if (this.animal != null) {
            this.pacienteAvulso = null;
            this.pacienteAvulsoDados = null;
            return;
        }
        this.pacienteAvulsoDados = normalizar(json);
        String resumo = normalizar(resumoTexto);
        if (resumo != null) {
            this.pacienteAvulso = resumo;
        }
    }

    public String obterIdentificacaoPaciente() {
        if (this.animal != null) {
            return this.animal.getNome();
        }
        return this.pacienteAvulso;
    }

    private static String normalizar(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
