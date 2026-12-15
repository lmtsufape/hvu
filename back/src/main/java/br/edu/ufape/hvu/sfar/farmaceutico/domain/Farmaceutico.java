package br.edu.ufape.hvu.sfar.farmaceutico.domain;

import br.edu.ufape.hvu.model.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@SuppressWarnings("serial")
@Entity
@Table(name = "farmaceutico")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class Farmaceutico extends Usuario {

    @Column(name = "crf", nullable = false, unique = true, length = 30)
    private String crf;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    public void atualizarDadosPerfil(String nome, String email, String telefone, String crfNormalizado) {
        setNome(nome);
        setEmail(email);
        setTelefone(telefone);
        this.crf = crfNormalizado;
    }

    public void alterarStatusAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}
