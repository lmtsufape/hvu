package br.edu.ufape.hvu.sfar.farmaceutico.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties(prefix = "sfar.bootstrap.farmaceutico")
@Getter
@Setter
public class FarmaceuticoBootstrapProperties {
    private String nome;
    private String email;
    private String cpf;
    private String telefone;
    private String crf;
    private String senha;

    public boolean estaConfigurado() {
        return naoVazio(nome)
                && naoVazio(email)
                && naoVazio(cpf)
                && naoVazio(crf)
                && naoVazio(senha);
    }

    private boolean naoVazio(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }
}
