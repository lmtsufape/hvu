package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.time.LocalDateTime;
import br.edu.ufape.hvu.model.Usuario;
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
@Table(name = "sfar_historico_solicitacao")
@Getter
@NoArgsConstructor
public class HistoricoSolicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitacao_id", nullable = false)
    private Solicitacao solicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", length = 40)
    private StatusSolicitacao statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", nullable = false, length = 40)
    private StatusSolicitacao statusNovo;

    @Column(name = "descricao", nullable = false, length = 600)
    private String descricao;

    public static HistoricoSolicitacao criar(
            Solicitacao solicitacao,
            Usuario usuario,
            StatusSolicitacao statusAnterior,
            StatusSolicitacao statusNovo,
            String descricao,
            LocalDateTime dataHora) {
        HistoricoSolicitacao hist = new HistoricoSolicitacao();
        hist.solicitacao = solicitacao;
        hist.usuario = usuario;
        hist.statusAnterior = statusAnterior;
        hist.statusNovo = statusNovo;
        String texto = descricao != null ? descricao.trim() : "";
        hist.descricao = texto.length() > 600 ? texto.substring(0, 597) + "..." : texto;
        hist.dataHora = dataHora != null ? dataHora : LocalDateTime.now();
        return hist;
    }
}
