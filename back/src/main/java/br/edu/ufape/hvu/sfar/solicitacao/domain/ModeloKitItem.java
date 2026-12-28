package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.shared.validation.SfarValidationUtils;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "sfar_modelo_kit_item")
@Getter
@Setter
@NoArgsConstructor
public class ModeloKitItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modelo_kit_id", nullable = false)
    private ModeloKit modeloKit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Column(name = "quantidade_padrao", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadePadrao;

    @Column(name = "observacao", length = 300)
    private String observacao;

    public static ModeloKitItem criar(Produto produto, int quantidadePadrao, String observacao) {
        return criar(produto, BigDecimal.valueOf(quantidadePadrao), observacao);
    }

    public static ModeloKitItem criar(Produto produto, BigDecimal quantidadePadrao, String observacao) {
        SfarValidationUtils.validarQuantidadePorTipoProduto(
                quantidadePadrao,
                produto != null && produto.isFracionavel(),
                produto != null ? produto.getNome() : "item do modelo");
        ModeloKitItem item = new ModeloKitItem();
        item.produto = produto;
        item.quantidadePadrao = quantidadePadrao.setScale(3, RoundingMode.HALF_UP);
        item.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim();
        return item;
    }
}
