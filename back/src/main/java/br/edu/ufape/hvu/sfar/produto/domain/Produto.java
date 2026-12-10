package br.edu.ufape.hvu.sfar.produto.domain;

import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "produto")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nome;

    @Column(length = 1000)
    private String descricao;

    @Column(nullable = false)
    private String categoria;

    @Column(name = "unidade_medida", nullable = false)
    private String unidadeMedida;

    @Column(name = "valor_unitario", nullable = false)
    private double valorUnitario;

    @Column(name = "documento_registro")
    private String documentoRegistro;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "controle_especial", nullable = false)
    private boolean controleEspecial = false;

    @Column(name = "exige_receituario", nullable = false)
    private boolean exigeReceituario = false;

    @Column(name = "estoque_minimo", nullable = false)
    private int estoqueMinimo = 0;

    @Column(name = "estoque_maximo")
    private Integer estoqueMaximo;

    public void validarRegrasDominio() {
        if (valorUnitario < 0) {
            throw new SfarDomainException("001", "Valor unitário deve ser maior ou igual a zero.");
        }
        if (estoqueMinimo < 0) {
            throw new SfarDomainException("001", "Estoque mínimo deve ser maior ou igual a zero.");
        }
        if (estoqueMaximo != null && estoqueMaximo < 0) {
            throw new SfarDomainException("001", "Estoque máximo deve ser maior ou igual a zero.");
        }
        if (estoqueMaximo != null && estoqueMaximo < estoqueMinimo) {
            throw new SfarDomainException("001", "Estoque máximo não pode ser menor que o estoque mínimo.");
        }
    }

    public void alterarStatus(boolean ativo) {
        this.ativo = ativo;
    }
}
