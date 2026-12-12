package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.util.ArrayList;
import java.util.List;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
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

    @Column(name = "quantidade_solicitada", nullable = false)
    private int quantidadeSolicitada;

    @Column(name = "quantidade_dispensada", nullable = false)
    private int quantidadeDispensada;

    @Column(name = "quantidade_devolvida", nullable = false)
    private int quantidadeDevolvida;

    @Column(name = "quantidade_descartada", nullable = false)
    private int quantidadeDescartada;

    @Column(name = "observacao", length = 500)
    private String observacao;

    @OneToMany(mappedBy = "itemSolicitacao", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataDispensacao ASC, id ASC")
    private List<DispensacaoItem> dispensacoes = new ArrayList<>();

    public static ItemSolicitacao criar(Produto produto, int quantidadeSolicitada, String observacao) {
        if (quantidadeSolicitada <= 0) {
            throw new SfarDomainException("A quantidade solicitada deve ser maior que zero.");
        }
        ItemSolicitacao item = new ItemSolicitacao();
        item.produto = produto;
        item.quantidadeSolicitada = quantidadeSolicitada;
        item.quantidadeDispensada = 0;
        item.quantidadeDevolvida = 0;
        item.quantidadeDescartada = 0;
        item.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim();
        return item;
    }

    public int getQuantidadeRestante() {
        return Math.max(0, this.quantidadeSolicitada - this.quantidadeDispensada);
    }

    public void registrarDispensacao(DispensacaoItem dispensacao) {
        if (dispensacao.getQuantidadeDispensada() <= 0) {
            throw new SfarDomainException("A quantidade dispensada deve ser maior que zero.");
        }
        if (this.quantidadeDispensada + dispensacao.getQuantidadeDispensada() > this.quantidadeSolicitada) {
            throw new SfarDomainException(
                    "A quantidade dispensada de " + this.produto.getNome()
                            + " excede a quantidade solicitada (" + this.quantidadeSolicitada + ").");
        }
        dispensacao.setItemSolicitacao(this);
        this.dispensacoes.add(dispensacao);
        this.quantidadeDispensada += dispensacao.getQuantidadeDispensada();
    }

    public void zerarDispensacoesEstornadas() {
        this.quantidadeDispensada = 0;
    }

    public void registrarDevolucaoReintegrada(int quantidade) {
        if (quantidade <= 0) {
            throw new SfarDomainException("A quantidade devolvida deve ser maior que zero.");
        }
        this.quantidadeDevolvida += quantidade;
    }

    public void registrarDescarteOuPerda(int quantidade) {
        if (quantidade <= 0) {
            throw new SfarDomainException("A quantidade descartada/extraviada deve ser maior que zero.");
        }
        this.quantidadeDescartada += quantidade;
    }
}
