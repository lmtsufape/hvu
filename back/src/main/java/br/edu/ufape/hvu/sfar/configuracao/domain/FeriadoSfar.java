package br.edu.ufape.hvu.sfar.configuracao.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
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
@Table(name = "sfar_feriado")
@Getter
@Setter
@NoArgsConstructor
public class FeriadoSfar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data", nullable = false, unique = true)
    private LocalDate data;

    @Column(name = "descricao", nullable = false, length = 160)
    private String descricao;

    @Column(name = "recorrente_anual", nullable = false)
    private boolean recorrenteAnual = false;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "criado_por_id")
    private Farmaceutico criadoPor;

    public static FeriadoSfar criar(LocalDate data, String descricao, boolean recorrenteAnual, Farmaceutico autor) {
        if (data == null) {
            throw new SfarDomainException("A data do feriado é obrigatória.");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new SfarDomainException("A descrição do feriado é obrigatória.");
        }
        FeriadoSfar feriado = new FeriadoSfar();
        feriado.setData(data);
        feriado.setDescricao(descricao.trim());
        feriado.setRecorrenteAnual(recorrenteAnual);
        feriado.setCriadoEm(LocalDateTime.now());
        feriado.setCriadoPor(autor);
        return feriado;
    }

    public boolean correspondeAData(LocalDate alvo) {
        if (alvo == null || this.data == null) {
            return false;
        }
        if (this.recorrenteAnual) {
            return alvo.getMonth() == this.data.getMonth()
                    && alvo.getDayOfMonth() == this.data.getDayOfMonth();
        }
        return this.data.equals(alvo);
    }
}
