package br.edu.ufape.hvu.sfar.estoque.domain;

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

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "saldo_anterior", nullable = false)
    private int saldoAnterior;

    @Column(name = "saldo_posterior", nullable = false)
    private int saldoPosterior;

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
        if (quantidade <= 0) {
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
        mov.quantidade = quantidade;
        mov.saldoAnterior = saldoAnterior;
        mov.saldoPosterior = saldoPosterior;
        mov.motivo = motivo.trim();
        mov.observacao = (observacao == null || observacao.isBlank()) ? null : observacao.trim();
        mov.referenciaId = referenciaId;
        mov.dataHora = dataHora != null ? dataHora : LocalDateTime.now();
        return mov;
    }
}
