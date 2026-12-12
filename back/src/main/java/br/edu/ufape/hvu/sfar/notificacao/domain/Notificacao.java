package br.edu.ufape.hvu.sfar.notificacao.domain;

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
import lombok.Setter;

@Entity
@Table(name = "sfar_notificacao")
@Getter
@Setter
@NoArgsConstructor
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinatario_id", nullable = false)
    private Usuario destinatario;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();

    @Column(name = "titulo", nullable = false, length = 180)
    private String titulo;

    @Column(name = "mensagem", nullable = false, columnDefinition = "TEXT")
    private String mensagem;

    @Column(name = "lida", nullable = false)
    private boolean lida;

    @Column(name = "lida_em")
    private LocalDateTime lidaEm;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_referencia", nullable = false, length = 40)
    private TipoReferenciaNotificacao tipoReferencia;

    @Column(name = "referencia_id")
    private Long referenciaId;

    public static Notificacao criar(
            Usuario destinatario,
            String titulo,
            String mensagem,
            TipoReferenciaNotificacao tipoReferencia,
            Long referenciaId,
            LocalDateTime agora) {
        Notificacao notif = new Notificacao();
        notif.destinatario = destinatario;
        String tituloNorm = titulo != null ? titulo.trim() : "Notificação SFAR";
        notif.titulo = tituloNorm.length() > 180 ? tituloNorm.substring(0, 177) + "..." : tituloNorm;
        notif.mensagem = mensagem != null ? mensagem.trim() : "";
        notif.tipoReferencia = tipoReferencia != null ? tipoReferencia : TipoReferenciaNotificacao.SOLICITACAO;
        notif.referenciaId = referenciaId;
        notif.lida = false;
        notif.dataCriacao = agora != null ? agora : LocalDateTime.now();
        return notif;
    }

    public void marcarComoLida(LocalDateTime agora) {
        if (!this.lida) {
            this.lida = true;
            this.lidaEm = agora != null ? agora : LocalDateTime.now();
        }
    }
}
