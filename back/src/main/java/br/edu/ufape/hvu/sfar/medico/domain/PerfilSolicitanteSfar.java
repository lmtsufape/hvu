package br.edu.ufape.hvu.sfar.medico.domain;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sfar_perfil_solicitante")
@Getter
@Setter
@NoArgsConstructor
public class PerfilSolicitanteSfar {

    @Id
    @Column(name = "medico_id")
    private Long medicoId;

    @Column(name = "somente_farmacia", nullable = false)
    private boolean somenteFarmacia = false;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm = LocalDateTime.now();

    public static PerfilSolicitanteSfar criar(Long medicoId, boolean somenteFarmacia) {
        PerfilSolicitanteSfar perfil = new PerfilSolicitanteSfar();
        perfil.setMedicoId(medicoId);
        perfil.setSomenteFarmacia(somenteFarmacia);
        perfil.setAtualizadoEm(LocalDateTime.now());
        return perfil;
    }

    public void atualizarEscopo(boolean somenteFarmacia) {
        this.somenteFarmacia = somenteFarmacia;
        this.atualizadoEm = LocalDateTime.now();
    }
}
