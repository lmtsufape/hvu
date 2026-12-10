package br.edu.ufape.hvu.sfar.estoque.domain;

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
@Table(name = "sfar_acesso_fisico")
@Getter
@Setter
@NoArgsConstructor
public class AcessoFisicoSfar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome_visitante", nullable = false, length = 255)
    private String nomeVisitante;

    @Column(name = "cpf", nullable = false, length = 20)
    private String cpf;

    @Column(name = "data_hora_entrada", nullable = false)
    private LocalDateTime dataHoraEntrada;

    @Column(name = "data_hora_saida")
    private LocalDateTime dataHoraSaida;

    @Column(name = "finalidade", nullable = false, length = 255)
    private String finalidade;

    @Column(name = "acompanhante", nullable = false, length = 255)
    private String acompanhante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmaceutico_id", nullable = false)
    private Farmaceutico farmaceutico;

    @Column(name = "observacao", columnDefinition = "TEXT")
    private String observacao;

    public void registrarSaida(LocalDateTime dataHoraSaida) {
        LocalDateTime horario = dataHoraSaida != null ? dataHoraSaida : LocalDateTime.now();
        if (this.dataHoraSaida != null) {
            throw new SfarDomainException("A saída deste visitante já foi registrada.");
        }
        if (horario.isBefore(this.dataHoraEntrada)) {
            throw new SfarDomainException("O horário de saída não pode ser anterior ao horário de entrada.");
        }
        this.dataHoraSaida = horario;
    }
}
