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
@Table(name = "sfar_reserva_kit_item")
@Getter
@Setter
@NoArgsConstructor
public class ReservaKitItem {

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

    @Column(name = "quantidade_reservada", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidadeReservada;

    @Column(name = "ativa", nullable = false)
    private boolean ativa = true;

    @Column(name = "data_reserva", nullable = false)
    private LocalDateTime dataReserva = LocalDateTime.now();

    @Column(name = "liberada_em")
    private LocalDateTime liberadaEm;

    public static ReservaKitItem criar(
            ItemSolicitacao item,
            Lote lote,
            Farmaceutico farmaceutico,
            BigDecimal quantidadeReservada,
            LocalDateTime agora) {
        SfarValidationUtils.validarQuantidadePorTipoProduto(
                quantidadeReservada,
                item.getProduto().isFracionavel() || lote.isFracionavel(),
                item.getProduto().getNome());
        if (lote.getProduto().getId() != item.getProduto().getId()) {
            throw new SfarDomainException(
                    "O lote " + lote.getNumeroLote() + " não pertence ao produto " + item.getProduto().getNome() + ".");
        }
        ReservaKitItem reserva = new ReservaKitItem();
        reserva.itemSolicitacao = item;
        reserva.lote = lote;
        reserva.farmaceutico = farmaceutico;
        reserva.quantidadeReservada = quantidadeReservada.setScale(3, RoundingMode.HALF_UP);
        reserva.ativa = true;
        reserva.dataReserva = agora != null ? agora : LocalDateTime.now();
        return reserva;
    }

    public void encerrar(LocalDateTime agora) {
        this.ativa = false;
        this.liberadaEm = agora != null ? agora : LocalDateTime.now();
    }
}
