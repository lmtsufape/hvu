package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.validation.SfarValidationUtils;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "sfar_item_solicitacao")
@Getter
@Setter
@NoArgsConstructor
public class ItemSolicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private Solicitacao solicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Column(name = "quantidade_solicitada", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeSolicitada;

    @Column(name = "quantidade_dispensada", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeDispensada = BigDecimal.ZERO;

    @Column(name = "quantidade_devolvida", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeDevolvida = BigDecimal.ZERO;

    @Column(name = "quantidade_descartada", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeDescartada = BigDecimal.ZERO;

    @Column(name = "observacao", length = 500)
    private String observacao;

    @OneToMany(mappedBy = "itemSolicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataDispensacao ASC, id ASC")
    private List<DispensacaoItem> dispensacoes = new ArrayList<>();

    public static ItemSolicitacao criar(Produto produto, int quantidadeSolicitada, String observacao) {
        return criar(produto, BigDecimal.valueOf(quantidadeSolicitada), observacao);
    }

    public static ItemSolicitacao criar(Produto produto, BigDecimal quantidadeSolicitada, String observacao) {
        SfarValidationUtils.validarQuantidadePorTipoProduto(
                quantidadeSolicitada,
                produto != null && produto.isFracionavel(),
                produto != null ? produto.getNome() : "item");
        ItemSolicitacao item = new ItemSolicitacao();
        item.produto = produto;
        item.quantidadeSolicitada = quantidadeSolicitada.setScale(3, RoundingMode.HALF_UP);
        item.quantidadeDispensada = BigDecimal.ZERO;
        item.quantidadeDevolvida = BigDecimal.ZERO;
        item.quantidadeDescartada = BigDecimal.ZERO;
        item.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim();
        return item;
    }

    public BigDecimal getQuantidadeRestante() {
        BigDecimal solicitada = this.quantidadeSolicitada != null ? this.quantidadeSolicitada : BigDecimal.ZERO;
        BigDecimal dispensada = this.quantidadeDispensada != null ? this.quantidadeDispensada : BigDecimal.ZERO;
        BigDecimal diff = solicitada.subtract(dispensada);
        return diff.compareTo(BigDecimal.ZERO) > 0 ? diff : BigDecimal.ZERO;
    }

    public void registrarDispensacao(DispensacaoItem dispensacao) {
        if (dispensacao.getQuantidadeDispensada() == null
                || dispensacao.getQuantidadeDispensada().compareTo(BigDecimal.ZERO) <= 0) {
            throw new SfarDomainException("A quantidade dispensada deve ser maior que zero.");
        }
        BigDecimal novoTotal = this.quantidadeDispensada.add(dispensacao.getQuantidadeDispensada());
        if (novoTotal.compareTo(this.quantidadeSolicitada) > 0) {
            throw new SfarDomainException(
                    "A quantidade dispensada de " + this.produto.getNome()
                            + " excede a quantidade solicitada ("
                            + this.quantidadeSolicitada.stripTrailingZeros().toPlainString() + ").");
        }
        dispensacao.setItemSolicitacao(this);
        this.dispensacoes.add(dispensacao);
        this.quantidadeDispensada = novoTotal.setScale(3, RoundingMode.HALF_UP);
    }

    public void zerarDispensacoesEstornadas() {
        this.quantidadeDispensada = BigDecimal.ZERO;
    }

    public void registrarDevolucaoReintegrada(BigDecimal quantidade) {
        if (quantidade == null || quantidade.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SfarDomainException("A quantidade devolvida deve ser maior que zero.");
        }
        this.quantidadeDevolvida = this.quantidadeDevolvida.add(quantidade).setScale(3, RoundingMode.HALF_UP);
    }

    public void registrarDescarteOuPerda(BigDecimal quantidade) {
        if (quantidade == null || quantidade.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SfarDomainException("A quantidade descartada/extraviada deve ser maior que zero.");
        }
        this.quantidadeDescartada = this.quantidadeDescartada.add(quantidade).setScale(3, RoundingMode.HALF_UP);
    }
}
