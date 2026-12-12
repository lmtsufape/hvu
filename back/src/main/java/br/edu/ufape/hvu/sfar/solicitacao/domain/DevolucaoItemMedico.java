package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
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
@Table(name = "sfar_devolucao_item_medico")
@Getter
@Setter
@NoArgsConstructor
public class DevolucaoItemMedico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private Solicitacao solicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_solicitacao_id", nullable = false)
    private ItemSolicitacao itemSolicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false)
    private Lote lote;

    @Column(name = "quantidade_informada", nullable = false)
    private int quantidadeInformada;

    @Column(name = "observacao", length = 500)
    private String observacao;

    @Column(name = "conferido", nullable = false)
    private boolean conferido;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public static DevolucaoItemMedico criar(
            Solicitacao solicitacao,
            ItemSolicitacao itemSolicitacao,
            Lote lote,
            int quantidadeInformada,
            String observacao,
            LocalDateTime agora) {
        if (quantidadeInformada <= 0) {
            throw new SfarDomainException("A quantidade informada para devolução deve ser maior que zero.");
        }
        DevolucaoItemMedico reg = new DevolucaoItemMedico();
        reg.solicitacao = solicitacao;
        reg.itemSolicitacao = itemSolicitacao;
        reg.lote = lote;
        reg.quantidadeInformada = quantidadeInformada;
        reg.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim();
        reg.conferido = false;
        reg.criadoEm = agora != null ? agora : LocalDateTime.now();
        return reg;
    }
}
