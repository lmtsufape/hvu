package br.edu.ufape.hvu.sfar.solicitacao.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sfar_protocolo_contador")
@Getter
@Setter
@NoArgsConstructor
public class ProtocoloContador {

    @Id
    @Column(name = "ano", nullable = false)
    private Integer ano;

    @Column(name = "ultimo_numero", nullable = false)
    private int ultimoNumero;

    public ProtocoloContador(Integer ano, int ultimoNumero) {
        this.ano = ano;
        this.ultimoNumero = ultimoNumero;
    }

    public String proximoProtocolo() {
        this.ultimoNumero++;
        return String.format("SFAR-%04d-%04d", this.ano, this.ultimoNumero);
    }
}
