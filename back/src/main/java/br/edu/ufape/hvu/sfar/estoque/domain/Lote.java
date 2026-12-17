package br.edu.ufape.hvu.sfar.estoque.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import lombok.Setter;

@Entity
@Table(name = "sfar_lote")
@Getter
@Setter
@NoArgsConstructor
public class Lote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nota_entrada_id")
    private NotaEntrada notaEntrada;

    @Column(name = "numero_lote", nullable = false, length = 80)
    private String numeroLote;

    @Column(name = "fabricante", nullable = false, length = 160)
    private String fabricante;

    @Column(name = "data_fabricacao")
    private LocalDate dataFabricacao;

    @Column(name = "data_validade", nullable = false)
    private LocalDate dataValidade;

    @Column(name = "quantidade_inicial", nullable = false)
    private int quantidadeInicial;

    @Column(name = "quantidade_atual", nullable = false)
    private int quantidadeAtual;

    @Column(name = "valor_unitario_compra", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorUnitarioCompra;

    @Column(name = "localizacao_armazenamento", length = 120)
    private String localizacaoArmazenamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false, length = 30)
    private SituacaoLote situacao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public static Lote criarNovo(
            Produto produto,
            NotaEntrada notaEntrada,
            String numeroLote,
            String fabricante,
            LocalDate dataFabricacao,
            LocalDate dataValidade,
            int quantidadeInicial,
            BigDecimal valorUnitarioCompra,
            String localizacaoArmazenamento,
            LocalDate dataReferencia) {
        if (quantidadeInicial <= 0) {
            throw new SfarDomainException("A quantidade inicial do lote deve ser maior que zero.");
        }
        if (valorUnitarioCompra == null || valorUnitarioCompra.compareTo(BigDecimal.ZERO) < 0) {
            throw new SfarDomainException("O valor unitário de compra não pode ser negativo.");
        }
        if (dataFabricacao != null && dataValidade != null && dataFabricacao.isAfter(dataValidade)) {
            throw new SfarDomainException("A data de fabricação não pode ser posterior à data de validade.");
        }

        Lote lote = new Lote();
        lote.setProduto(produto);
        lote.setNotaEntrada(notaEntrada);
        lote.setNumeroLote(numeroLote.trim());
        lote.setFabricante(fabricante.trim());
        lote.setDataFabricacao(dataFabricacao);
        lote.setDataValidade(dataValidade);
        lote.setQuantidadeInicial(quantidadeInicial);
        lote.setQuantidadeAtual(quantidadeInicial);
        lote.setValorUnitarioCompra(valorUnitarioCompra);
        lote.setLocalizacaoArmazenamento(
                localizacaoArmazenamento == null || localizacaoArmazenamento.isBlank()
                        ? null
                        : localizacaoArmazenamento.trim());
        lote.setSituacao(dataValidade.isBefore(dataReferencia)
                ? SituacaoLote.VENCIDO
                : SituacaoLote.DISPONIVEL);
        lote.setCriadoEm(LocalDateTime.now());
        return lote;
    }

    public int debitarParaBaixaEspecial(int quantidade, LocalDate hoje) {
        if (quantidade <= 0) {
            throw new SfarDomainException("A quantidade para baixa deve ser maior que zero.");
        }
        if (quantidade > this.quantidadeAtual) {
            throw new SfarDomainException(
                    "Saldo insuficiente no lote " + this.numeroLote + " (disponível: " + this.quantidadeAtual + ").");
        }
        int saldoAnterior = this.quantidadeAtual;
        this.quantidadeAtual -= quantidade;
        sincronizarSituacaoAposAlteracaoSaldo(hoje);
        return saldoAnterior;
    }

    public int debitarParaConsumo(int quantidade, LocalDate hoje) {
        if (this.situacao != SituacaoLote.DISPONIVEL) {
            throw new SfarDomainException(
                    "Lote " + this.numeroLote + " não está disponível para consumo (situação: " + this.situacao + ").");
        }
        if (this.dataValidade.isBefore(hoje)) {
            this.situacao = SituacaoLote.VENCIDO;
            throw new SfarDomainException("Lote " + this.numeroLote + " está vencido e não pode ser dispensado.");
        }
        return debitarParaBaixaEspecial(quantidade, hoje);
    }

    public int estornarConsumo(int quantidade, LocalDate hoje) {
        if (quantidade <= 0) {
            throw new SfarDomainException("A quantidade para estorno deve ser maior que zero.");
        }
        int saldoAnterior = this.quantidadeAtual;
        this.quantidadeAtual += quantidade;
        sincronizarSituacaoAposAlteracaoSaldo(hoje);
        return saldoAnterior;
    }

    public int ajustarSaldo(int novoSaldo, LocalDate hoje) {
        if (novoSaldo < 0) {
            throw new SfarDomainException("O novo saldo de inventário não pode ser negativo.");
        }
        if (novoSaldo == this.quantidadeAtual) {
            throw new SfarDomainException("O novo saldo informado é igual ao saldo atual do lote.");
        }
        int saldoAnterior = this.quantidadeAtual;
        this.quantidadeAtual = novoSaldo;
        sincronizarSituacaoAposAlteracaoSaldo(hoje);
        return saldoAnterior;
    }

    public void alterarSituacao(SituacaoLote novaSituacao, LocalDate hoje) {
        if (novaSituacao == null) {
            throw new SfarDomainException("Informe a nova situação do lote.");
        }
        if (novaSituacao == SituacaoLote.ESGOTADO && this.quantidadeAtual > 0) {
            throw new SfarDomainException("Somente lotes com saldo zero podem receber situação ESGOTADO.");
        }
        if (novaSituacao == SituacaoLote.DISPONIVEL) {
            if (this.quantidadeAtual == 0) {
                throw new SfarDomainException("Não é possível tornar DISPONIVEL um lote com saldo zero.");
            }
            if (this.dataValidade.isBefore(hoje)) {
                throw new SfarDomainException("Não é possível tornar DISPONIVEL um lote com validade vencida.");
            }
        }
        if (novaSituacao == SituacaoLote.QUARENTENA && this.quantidadeAtual == 0) {
            throw new SfarDomainException("Não é possível colocar em QUARENTENA um lote esgotado.");
        }
        if (novaSituacao == SituacaoLote.VENCIDO) {
            if (this.quantidadeAtual == 0) {
                throw new SfarDomainException("Não é possível marcar como VENCIDO um lote esgotado.");
            }
            if (!this.dataValidade.isBefore(hoje)) {
                throw new SfarDomainException("Não é possível marcar como VENCIDO um lote dentro do prazo de validade.");
            }
        }
        this.situacao = novaSituacao;
    }

    public LocalDate alterarValidade(LocalDate novaValidade, LocalDate hoje) {
        if (novaValidade == null) {
            throw new SfarDomainException("Informe a nova data de validade do lote.");
        }
        if (this.dataFabricacao != null && novaValidade.isBefore(this.dataFabricacao)) {
            throw new SfarDomainException("A data de validade não pode ser anterior à data de fabricação do lote.");
        }
        LocalDate validadeAnterior = this.dataValidade;
        this.dataValidade = novaValidade;
        if (this.quantidadeAtual > 0) {
            if (novaValidade.isBefore(hoje)) {
                this.situacao = SituacaoLote.VENCIDO;
            } else if (this.situacao == SituacaoLote.VENCIDO) {
                this.situacao = SituacaoLote.DISPONIVEL;
            }
        }
        return validadeAnterior;
    }

    public boolean marcarVencidoSeExpirado(LocalDate hoje) {
        if (this.dataValidade.isBefore(hoje)
                && this.quantidadeAtual > 0
                && this.situacao != SituacaoLote.VENCIDO) {
            this.situacao = SituacaoLote.VENCIDO;
            return true;
        }
        return false;
    }

    public BigDecimal calcularValorTotalAtual() {
        if (this.valorUnitarioCompra == null) {
            return BigDecimal.ZERO;
        }
        return this.valorUnitarioCompra.multiply(BigDecimal.valueOf(this.quantidadeAtual));
    }

    private void sincronizarSituacaoAposAlteracaoSaldo(LocalDate hoje) {
        if (this.quantidadeAtual == 0) {
            this.situacao = SituacaoLote.ESGOTADO;
        } else if (this.dataValidade.isBefore(hoje)) {
            this.situacao = SituacaoLote.VENCIDO;
        } else if (this.situacao == SituacaoLote.ESGOTADO) {
            this.situacao = SituacaoLote.DISPONIVEL;
        }
    }
}
