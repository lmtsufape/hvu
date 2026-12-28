package br.edu.ufape.hvu.sfar.estoque.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.model.Usuario;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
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

@Entity
@Table(name = "sfar_movimentacao_estoque")
@Getter
@NoArgsConstructor
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false)
    private Lote lote;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_movimentacao", nullable = false, length = 40)
    private TipoMovimentacao tipoMovimentacao;

    @Column(name = "quantidade", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    @Column(name = "saldo_anterior", nullable = false, precision = 12, scale = 3)
    private BigDecimal saldoAnterior;

    @Column(name = "saldo_posterior", nullable = false, precision = 12, scale = 3)
    private BigDecimal saldoPosterior;

    @Column(name = "unidade_movimentada", length = 30)
    private String unidadeMovimentada;

    @Column(name = "motivo", nullable = false, length = 255)
    private String motivo;

    @Column(name = "observacao", columnDefinition = "TEXT")
    private String observacao;

    @Column(name = "referencia_id")
    private Long referenciaId;

    public static MovimentacaoEstoque registrar(
            Lote lote,
            Usuario usuario,
            TipoMovimentacao tipoMovimentacao,
            int quantidade,
            int saldoAnterior,
            int saldoPosterior,
            String motivo,
            String observacao,
            Long referenciaId,
            LocalDateTime dataHora) {
        return registrar(
                lote, usuario, tipoMovimentacao,
                BigDecimal.valueOf(quantidade),
                BigDecimal.valueOf(saldoAnterior),
                BigDecimal.valueOf(saldoPosterior),
                motivo, observacao, referenciaId, dataHora);
    }

    public static MovimentacaoEstoque registrar(
            Lote lote,
            Usuario usuario,
            TipoMovimentacao tipoMovimentacao,
            BigDecimal quantidade,
            BigDecimal saldoAnterior,
            BigDecimal saldoPosterior,
            String motivo,
            String observacao,
            Long referenciaId,
            LocalDateTime dataHora) {
        if (quantidade == null || quantidade.compareTo(BigDecimal.ZERO) <= 0) {
            throw new SfarDomainException("A quantidade movimentada deve ser maior que zero.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new SfarDomainException("O motivo da movimentação é obrigatório.");
        }
        MovimentacaoEstoque mov = new MovimentacaoEstoque();
        mov.lote = lote;
        mov.produto = lote.getProduto();
        mov.usuario = usuario;
        mov.tipoMovimentacao = tipoMovimentacao;
        mov.quantidade = quantidade.setScale(3, RoundingMode.HALF_UP);
        mov.saldoAnterior = (saldoAnterior != null ? saldoAnterior : BigDecimal.ZERO).setScale(3, RoundingMode.HALF_UP);
        mov.saldoPosterior = (saldoPosterior != null ? saldoPosterior : BigDecimal.ZERO).setScale(3, RoundingMode.HALF_UP);
        mov.unidadeMovimentada = lote.getUnidadeConsumo();
        mov.motivo = motivo.trim();
        mov.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim();
        mov.referenciaId = referenciaId;
        mov.dataHora = dataHora != null ? dataHora : LocalDateTime.now();
        return mov;
    }
}
