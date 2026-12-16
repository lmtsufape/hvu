package br.edu.ufape.hvu.sfar.estoque.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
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
@Table(name = "sfar_nota_entrada")
@Getter
@Setter
@NoArgsConstructor
public class NotaEntrada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fornecedor_id", nullable = false)
    private Fornecedor fornecedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmaceutico_id", nullable = false)
    private Farmaceutico farmaceutico;

    @Column(name = "numero_nota_fiscal", nullable = false, length = 60)
    private String numeroNotaFiscal;

    @Column(name = "serie", nullable = false, length = 20)
    private String serie = "";

    @Column(name = "data_emissao", nullable = false)
    private LocalDate dataEmissao;

    @Column(name = "data_recebimento", nullable = false)
    private LocalDate dataRecebimento;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "processo_vinculado", length = 120)
    private String processoVinculado;

    @Column(name = "ateste_tecnico", nullable = false, length = 255)
    private String atesteTecnico;

    @Column(name = "arquivo_pdf_path", length = 500)
    private String arquivoPdfPath;

    @Column(name = "arquivo_pdf_nome", length = 255)
    private String arquivoPdfNome;

    @Column(name = "observacao", columnDefinition = "TEXT")
    private String observacao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    public boolean possuiPdf() {
        return arquivoPdfPath != null && !arquivoPdfPath.isBlank();
    }

    public void anexarPdf(String path, String nomeOriginal) {
        this.arquivoPdfPath = path;
        this.arquivoPdfNome = nomeOriginal;
    }

    public void atualizarCabecalho(
            Fornecedor fornecedor,
            String numeroNotaFiscal,
            String serie,
            LocalDate dataEmissao,
            LocalDate dataRecebimento,
            BigDecimal valorTotal,
            String processoVinculado,
            String atesteTecnico,
            String observacao) {
        this.fornecedor = fornecedor;
        this.numeroNotaFiscal = numeroNotaFiscal;
        this.serie = serie;
        this.dataEmissao = dataEmissao;
        this.dataRecebimento = dataRecebimento;
        this.valorTotal = valorTotal;
        this.processoVinculado = processoVinculado;
        this.atesteTecnico = atesteTecnico;
        this.observacao = observacao;
    }
}
