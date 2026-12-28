package br.edu.ufape.hvu.sfar.estoque.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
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

    @Column(name = "conteudo_por_unidade", precision = 12, scale = 3)
    private BigDecimal conteudoPorUnidade;

    @Column(name = "unidade_conteudo", length = 30)
    private String unidadeConteudo;

    @Column(name = "conteudo_aberto_atual", nullable = false, precision = 12, scale = 3)
    private BigDecimal conteudoAbertoAtual = BigDecimal.ZERO;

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
        return criarNovo(
                produto, notaEntrada, numeroLote, fabricante, dataFabricacao, dataValidade,
                quantidadeInicial, valorUnitarioCompra, localizacaoArmazenamento,
                null, null, dataReferencia);
    }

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
            BigDecimal conteudoPorUnidadeInformado,
            String unidadeConteudoInformada,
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

        BigDecimal conteudoFinal = null;
        String unidadeFinal = null;
        if (produto != null && produto.isFracionavel()) {
            conteudoFinal = conteudoPorUnidadeInformado != null
                    ? conteudoPorUnidadeInformado
                    : produto.getConteudoPorUnidade();
            unidadeFinal = (unidadeConteudoInformada != null && !unidadeConteudoInformada.isBlank())
                    ? unidadeConteudoInformada.trim()
                    : produto.getUnidadeConteudo();
            if (conteudoFinal == null || conteudoFinal.compareTo(BigDecimal.ZERO) <= 0) {
                throw new SfarDomainException("Informe o volume/conteúdo por frasco/unidade maior que zero para este lote.");
            }
            if (unidadeFinal == null || unidadeFinal.isBlank()) {
                throw new SfarDomainException("Informe a unidade de conteúdo (ex.: mL) para este lote.");
            }
            conteudoFinal = conteudoFinal.setScale(3, RoundingMode.HALF_UP);
        } else if (conteudoPorUnidadeInformado != null) {
            if (conteudoPorUnidadeInformado.compareTo(BigDecimal.ZERO) <= 0) {
                throw new SfarDomainException("O conteúdo por frasco/unidade deve ser maior que zero.");
            }
            conteudoFinal = conteudoPorUnidadeInformado.setScale(3, RoundingMode.HALF_UP);
            unidadeFinal = (unidadeConteudoInformada != null && !unidadeConteudoInformada.isBlank())
                    ? unidadeConteudoInformada.trim()
                    : "mL";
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
        lote.setConteudoPorUnidade(conteudoFinal);
        lote.setUnidadeConteudo(unidadeFinal);
        lote.setConteudoAbertoAtual(BigDecimal.ZERO);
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

    public boolean isFracionavel() {
        return this.conteudoPorUnidade != null && this.conteudoPorUnidade.compareTo(BigDecimal.ZERO) > 0;
    }

    public String getUnidadeConsumo() {
        if (isFracionavel() && this.unidadeConteudo != null && !this.unidadeConteudo.isBlank()) {
            return this.unidadeConteudo;
        }
        return this.produto != null ? this.produto.getUnidadeMedida() : null;
    }

    public BigDecimal getSaldoTotalConteudo() {
        if (isFracionavel()) {
            BigDecimal aberto = this.conteudoAbertoAtual != null ? this.conteudoAbertoAtual : BigDecimal.ZERO;
            return this.conteudoPorUnidade.multiply(BigDecimal.valueOf(this.quantidadeAtual))
                    .add(aberto)
                    .setScale(3, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(this.quantidadeAtual).setScale(3, RoundingMode.HALF_UP);
    }

    public BigDecimal getUnidadesEquivalentes() {
        if (isFracionavel()) {
            return getSaldoTotalConteudo().divide(this.conteudoPorUnidade, 4, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(this.quantidadeAtual);
    }

    public boolean possuiSaldo() {
        return getSaldoTotalConteudo().compareTo(BigDecimal.ZERO) > 0;
    }

    public int debitarParaBaixaEspecial(int quantidade, LocalDate hoje) {
        return debitarParaBaixaEspecial(BigDecimal.valueOf(quantidade), hoje).intValue();
    }

    public BigDecimal debitarParaBaixaEspecial(BigDecimal quantidade, LocalDate hoje) {
        String nomeProduto = this.produto != null ? this.produto.getNome() : this.numeroLote;
        SfarValidationUtils.validarQuantidadePorTipoProduto(quantidade, isFracionavel(), nomeProduto);
        BigDecimal saldoAnterior = getSaldoTotalConteudo();
        if (quantidade.compareTo(saldoAnterior) > 0) {
            throw new SfarDomainException(
                    "Saldo insuficiente no lote " + this.numeroLote
                            + " (disponível: " + formatarQtd(saldoAnterior)
                            + (getUnidadeConsumo() != null ? " " + getUnidadeConsumo() : "") + ").");
        }
        aplicarSaldoTotalConteudo(saldoAnterior.subtract(quantidade));
        sincronizarSituacaoAposAlteracaoSaldo(hoje);
        return saldoAnterior;
    }

    public int debitarParaConsumo(int quantidade, LocalDate hoje) {
        return debitarParaConsumo(BigDecimal.valueOf(quantidade), hoje).intValue();
    }

    public BigDecimal debitarParaConsumo(BigDecimal quantidade, LocalDate hoje) {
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
        return estornarConsumo(BigDecimal.valueOf(quantidade), hoje).intValue();
    }

    public BigDecimal estornarConsumo(BigDecimal quantidade, LocalDate hoje) {
        String nomeProduto = this.produto != null ? this.produto.getNome() : this.numeroLote;
        SfarValidationUtils.validarQuantidadePorTipoProduto(quantidade, isFracionavel(), nomeProduto);
        BigDecimal saldoAnterior = getSaldoTotalConteudo();
        aplicarSaldoTotalConteudo(saldoAnterior.add(quantidade));
        sincronizarSituacaoAposAlteracaoSaldo(hoje);
        return saldoAnterior;
    }

    public int ajustarSaldo(int novoSaldo, LocalDate hoje) {
        return ajustarSaldo(novoSaldo, null, null, hoje).intValue();
    }

    public BigDecimal ajustarSaldo(
            int novoSaldoFechados,
            BigDecimal novoConteudoAberto,
            BigDecimal novoConteudoPorUnidade,
            LocalDate hoje) {
        if (novoSaldoFechados < 0) {
            throw new SfarDomainException("O novo saldo de inventário não pode ser negativo.");
        }
        BigDecimal saldoAnterior = getSaldoTotalConteudo();

        if (isFracionavel() || novoConteudoPorUnidade != null) {
            BigDecimal capacidadeAlvo = novoConteudoPorUnidade != null
                    ? novoConteudoPorUnidade.setScale(3, RoundingMode.HALF_UP)
                    : this.conteudoPorUnidade;
            if (capacidadeAlvo == null || capacidadeAlvo.compareTo(BigDecimal.ZERO) <= 0) {
                throw new SfarDomainException("O conteúdo por frasco/unidade deve ser maior que zero.");
            }
            BigDecimal abertoAlvo = novoConteudoAberto != null
                    ? novoConteudoAberto.setScale(3, RoundingMode.HALF_UP)
                    : (this.conteudoAbertoAtual != null ? this.conteudoAbertoAtual : BigDecimal.ZERO);
            if (abertoAlvo.compareTo(BigDecimal.ZERO) < 0) {
                throw new SfarDomainException("O saldo restante no frasco aberto não pode ser negativo.");
            }
            if (abertoAlvo.compareTo(capacidadeAlvo) >= 0) {
                throw new SfarDomainException(
                        "O saldo do frasco aberto deve ser menor que o conteúdo de 1 frasco ("
                                + formatarQtd(capacidadeAlvo) + " "
                                + (this.unidadeConteudo != null ? this.unidadeConteudo : "mL") + ").");
            }
            boolean capacidadeMudou = this.conteudoPorUnidade == null
                    || this.conteudoPorUnidade.compareTo(capacidadeAlvo) != 0;
            boolean abertoMudou = (this.conteudoAbertoAtual == null ? BigDecimal.ZERO : this.conteudoAbertoAtual)
                    .compareTo(abertoAlvo) != 0;
            if (novoSaldoFechados == this.quantidadeAtual && !abertoMudou && !capacidadeMudou) {
                throw new SfarDomainException("O novo saldo informado é igual ao saldo atual do lote.");
            }
            this.conteudoPorUnidade = capacidadeAlvo;
            if (this.unidadeConteudo == null || this.unidadeConteudo.isBlank()) {
                this.unidadeConteudo = (this.produto != null && this.produto.getUnidadeConteudo() != null)
                        ? this.produto.getUnidadeConteudo()
                        : "mL";
            }
            this.quantidadeAtual = novoSaldoFechados;
            this.conteudoAbertoAtual = abertoAlvo;
            sincronizarSituacaoAposAlteracaoSaldo(hoje);
            return saldoAnterior;
        }

        if (novoConteudoAberto != null && novoConteudoAberto.compareTo(BigDecimal.ZERO) > 0) {
            throw new SfarDomainException("Este lote não é fracionável; ajuste apenas a quantidade inteira.");
        }
        if (novoSaldoFechados == this.quantidadeAtual) {
            throw new SfarDomainException("O novo saldo informado é igual ao saldo atual do lote.");
        }
        this.quantidadeAtual = novoSaldoFechados;
        this.conteudoAbertoAtual = BigDecimal.ZERO;
        sincronizarSituacaoAposAlteracaoSaldo(hoje);
        return saldoAnterior;
    }

    public void alterarSituacao(SituacaoLote novaSituacao, LocalDate hoje) {
        if (novaSituacao == null) {
            throw new SfarDomainException("Informe a nova situação do lote.");
        }
        boolean temSaldo = possuiSaldo();
        if (novaSituacao == SituacaoLote.ESGOTADO && temSaldo) {
            throw new SfarDomainException("Somente lotes com saldo zero podem receber situação ESGOTADO.");
        }
        if (novaSituacao == SituacaoLote.DISPONIVEL) {
            if (!temSaldo) {
                throw new SfarDomainException("Não é possível tornar DISPONIVEL um lote com saldo zero.");
            }
            if (this.dataValidade.isBefore(hoje)) {
                throw new SfarDomainException("Não é possível tornar DISPONIVEL um lote com validade vencida.");
            }
        }
        if (novaSituacao == SituacaoLote.QUARENTENA && !temSaldo) {
            throw new SfarDomainException("Não é possível colocar em QUARENTENA um lote esgotado.");
        }
        if (novaSituacao == SituacaoLote.VENCIDO) {
            if (!temSaldo) {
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
        if (possuiSaldo()) {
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
                && possuiSaldo()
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
        if (isFracionavel()) {
            return this.valorUnitarioCompra
                    .multiply(getSaldoTotalConteudo())
                    .divide(this.conteudoPorUnidade, 2, RoundingMode.HALF_UP);
        }
        return this.valorUnitarioCompra.multiply(BigDecimal.valueOf(this.quantidadeAtual));
    }

    private void aplicarSaldoTotalConteudo(BigDecimal novoTotal) {
        if (novoTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new SfarDomainException("O saldo do lote não pode ficar negativo.");
        }
        if (!isFracionavel()) {
            this.quantidadeAtual = novoTotal.stripTrailingZeros().intValueExact();
            this.conteudoAbertoAtual = BigDecimal.ZERO;
            return;
        }
        BigDecimal normalizado = novoTotal.setScale(3, RoundingMode.HALF_UP);
        BigDecimal[] divRem = normalizado.divideAndRemainder(this.conteudoPorUnidade);
        int fechados = divRem[0].intValueExact();
        BigDecimal aberto = divRem[1].setScale(3, RoundingMode.HALF_UP);
        if (aberto.compareTo(this.conteudoPorUnidade) >= 0) {
            fechados += 1;
            aberto = aberto.subtract(this.conteudoPorUnidade).setScale(3, RoundingMode.HALF_UP);
        }
        this.quantidadeAtual = fechados;
        this.conteudoAbertoAtual = aberto;
    }

    private void sincronizarSituacaoAposAlteracaoSaldo(LocalDate hoje) {
        if (!possuiSaldo()) {
            this.situacao = SituacaoLote.ESGOTADO;
        } else if (this.dataValidade.isBefore(hoje)) {
            this.situacao = SituacaoLote.VENCIDO;
        } else if (this.situacao == SituacaoLote.ESGOTADO) {
            this.situacao = SituacaoLote.DISPONIVEL;
        }
    }

    private static String formatarQtd(BigDecimal valor) {
        if (valor == null) {
            return "0";
        }
        return valor.stripTrailingZeros().toPlainString();
    }
}
