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
@Table(name = "sfar_dispensacao_item")
@Getter
@Setter
@NoArgsConstructor
public class DispensacaoItem {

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

    @Column(name = "quantidade_dispensada", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeDispensada;

    @Column(name = "data_dispensacao", nullable = false)
    private LocalDateTime dataDispensacao = LocalDateTime.now();

    @Column(name = "numero_receituario", length = 120)
    private String numeroReceituario;

    @Column(name = "estornada", nullable = false)
    private boolean estornada;

    public static DispensacaoItem criar(
            ItemSolicitacao item,
            Lote lote,
            Farmaceutico farmaceutico,
            int quantidadeDispensada,
            String numeroReceituario,
            LocalDateTime agora) {
        return criar(item, lote, farmaceutico, BigDecimal.valueOf(quantidadeDispensada), numeroReceituario, agora);
    }

    public static DispensacaoItem criar(
            ItemSolicitacao item,
            Lote lote,
            Farmaceutico farmaceutico,
            BigDecimal quantidadeDispensada,
            String numeroReceituario,
            LocalDateTime agora) {
        SfarValidationUtils.validarQuantidadePorTipoProduto(
                quantidadeDispensada,
                item.getProduto().isFracionavel() || lote.isFracionavel(),
                item.getProduto().getNome());
        String receituarioNormalizado = (numeroReceituario == null || numeroReceituario.isBlank())
                ? null
                : numeroReceituario.trim();
        if ((item.getProduto().isExigeReceituario() || item.getProduto().isControleEspecial())
                && receituarioNormalizado == null) {
            throw new SfarDomainException(
                    "O número do receituário é obrigatório para dispensar " + item.getProduto().getNome() + ".");
        }
        if (lote.getProduto().getId() != item.getProduto().getId()) {
            throw new SfarDomainException(
                    "O lote " + lote.getNumeroLote() + " não pertence ao produto " + item.getProduto().getNome() + ".");
        }

        DispensacaoItem disp = new DispensacaoItem();
        disp.itemSolicitacao = item;
        disp.lote = lote;
        disp.farmaceutico = farmaceutico;
        disp.quantidadeDispensada = quantidadeDispensada.setScale(3, RoundingMode.HALF_UP);
        disp.dataDispensacao = agora != null ? agora : LocalDateTime.now();
        disp.numeroReceituario = receituarioNormalizado;
        disp.estornada = false;
        return disp;
    }

    public void marcarEstornada() {
        this.estornada = true;
    }
}
