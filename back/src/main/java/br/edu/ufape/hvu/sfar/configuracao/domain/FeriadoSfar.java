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

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Column(name = "data_fim", nullable = false)
    private LocalDate dataFim;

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
        return criar(data, data, descricao, recorrenteAnual, autor);
    }

    public static FeriadoSfar criar(
            LocalDate dataInicio,
            LocalDate dataFim,
            String descricao,
            boolean recorrenteAnual,
            Farmaceutico autor) {
        FeriadoSfar feriado = new FeriadoSfar();
        feriado.atualizar(dataInicio, dataFim, descricao, recorrenteAnual);
        feriado.setCriadoEm(LocalDateTime.now());
        feriado.setCriadoPor(autor);
        return feriado;
    }

    public void atualizar(LocalDate dataInicio, LocalDate dataFimInformada, String descricao, boolean recorrenteAnual) {
        if (dataInicio == null) {
            throw new SfarDomainException("A data inicial do feriado/recesso é obrigatória.");
        }
        LocalDate fimEfetivo = dataFimInformada != null ? dataFimInformada : dataInicio;
        if (fimEfetivo.isBefore(dataInicio)) {
            throw new SfarDomainException("A data final não pode ser anterior à data inicial.");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new SfarDomainException("A descrição do feriado/recesso é obrigatória.");
        }
        if (recorrenteAnual && !fimEfetivo.equals(dataInicio) && fimEfetivo.getYear() != dataInicio.getYear()) {
            throw new SfarDomainException("Períodos recorrentes anuais devem iniciar e terminar no mesmo ano.");
        }
        this.data = dataInicio;
        this.dataFim = fimEfetivo;
        this.descricao = descricao.trim();
        this.recorrenteAnual = recorrenteAnual;
    }

    public boolean correspondeAData(LocalDate alvo) {
        if (alvo == null || this.data == null) {
            return false;
        }
        LocalDate fim = this.dataFim != null ? this.dataFim : this.data;
        if (this.recorrenteAnual) {
            int ano = alvo.getYear();
            LocalDate iniAno = ajustarParaAno(this.data, ano);
            LocalDate fimAno = ajustarParaAno(fim, ano);
            return !alvo.isBefore(iniAno) && !alvo.isAfter(fimAno);
        }
        return !alvo.isBefore(this.data) && !alvo.isAfter(fim);
    }

    private LocalDate ajustarParaAno(LocalDate origem, int ano) {
        int dia = Math.min(origem.getDayOfMonth(), LocalDate.of(ano, origem.getMonth(), 1).lengthOfMonth());
        return LocalDate.of(ano, origem.getMonth(), dia);
    }
}
