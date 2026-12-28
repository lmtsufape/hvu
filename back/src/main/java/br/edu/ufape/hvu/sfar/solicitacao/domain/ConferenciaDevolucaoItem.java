package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.validation.SfarValidationUtils;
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
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sfar_conferencia_devolucao_item")
@Getter
@Setter
@NoArgsConstructor
public class ConferenciaDevolucaoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_solicitacao_id", nullable = false)
    private ItemSolicitacao itemSolicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false)
    private Lote lote;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmaceutico_id", nullable = false)
    private Farmaceutico farmaceutico;

    @Column(name = "data_registro", nullable = false)
    private LocalDateTime dataRegistro = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "destinacao", nullable = false, length = 40)
    private DestinacaoItem destinacao;

    @Column(name = "quantidade", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "numero_receituario", length = 120)
    private String numeroReceituario;

    @Column(name = "justificativa", length = 500)
    private String justificativa;

    @Column(name = "reintegrado_ao_estoque", nullable = false)
    private boolean reintegradoAoEstoque;

    @Column(name = "regularizado_no_prazo", nullable = false)
    private boolean regularizadoNoPrazo = true;

    @Column(name = "observacao", columnDefinition = "TEXT")
    private String observacao;

    public static ConferenciaDevolucaoItem criar(
            ItemSolicitacao item,
            Lote lote,
            Farmaceutico farmaceutico,
            DestinacaoItem destinacao,
            int quantidade,
            String numeroReceituario,
            String justificativa,
            boolean reintegradoAoEstoque,
            boolean regularizadoNoPrazo,
            String observacao,
            LocalDateTime agora) {
        return criar(item, lote, farmaceutico, destinacao, BigDecimal.valueOf(quantidade),
                numeroReceituario, justificativa, reintegradoAoEstoque, regularizadoNoPrazo, observacao, agora);
    }

    public static ConferenciaDevolucaoItem criar(
            ItemSolicitacao item,
            Lote lote,
            Farmaceutico farmaceutico,
            DestinacaoItem destinacao,
            BigDecimal quantidade,
            String numeroReceituario,
            String justificativa,
            boolean reintegradoAoEstoque,
            boolean regularizadoNoPrazo,
            String observacao,
            LocalDateTime agora) {
        if (destinacao == null) {
            throw new SfarDomainException("Informe a destinação do item na conferência.");
        }
        SfarValidationUtils.validarQuantidadePorTipoProduto(
                quantidade,
                item.getProduto().isFracionavel() || lote.isFracionavel(),
                item.getProduto().getNome());
        if (lote.getProduto().getId() != item.getProduto().getId()) {
            throw new SfarDomainException(
                    "O lote " + lote.getNumeroLote() + " não pertence ao produto " + item.getProduto().getNome() + ".");
        }
        String justNorm = normalizar(justificativa);
        if (destinacao.exigeJustificativa() && justNorm == null) {
            throw new SfarDomainException(
                    "A justificativa é obrigatória para destinação " + destinacao + " (" + item.getProduto().getNome() + ").");
        }
        String recNorm = normalizar(numeroReceituario);
        if (destinacao == DestinacaoItem.BAIXA_USO
                && (item.getProduto().isExigeReceituario() || item.getProduto().isControleEspecial())
                && recNorm == null) {
            throw new SfarDomainException(
                    "Informe o número do receituário para baixa de uso do item controlado " + item.getProduto().getNome() + ".");
        }

        ConferenciaDevolucaoItem conf = new ConferenciaDevolucaoItem();
        conf.itemSolicitacao = item;
        conf.lote = lote;
        conf.farmaceutico = farmaceutico;
        conf.dataRegistro = agora != null ? agora : LocalDateTime.now();
        conf.destinacao = destinacao;
        conf.quantidade = quantidade.setScale(3, RoundingMode.HALF_UP);
        conf.numeroReceituario = recNorm;
        conf.justificativa = justNorm;
        conf.reintegradoAoEstoque = reintegradoAoEstoque;
        conf.regularizadoNoPrazo = regularizadoNoPrazo;
        conf.observacao = normalizar(observacao);
        return conf;
    }

    private static String normalizar(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
