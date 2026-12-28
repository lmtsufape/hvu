package br.edu.ufape.hvu.repository.seeders;

import br.edu.ufape.hvu.model.Endereco;
import br.edu.ufape.hvu.model.Usuario;
import br.edu.ufape.hvu.repository.UsuarioRepository;
import com.github.javafaker.Faker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UsuarioSeeder {
    private final UsuarioRepository usuarioRepository;

    public void init() {
        if (usuarioRepository.count() > 0) {
            return;
        }
        Faker faker = SeederDataGenerator.novoFakerPtBr();
        for (int i = 0; i < 3; i++) {
            Endereco endereco = criarEndereco(faker);
            Usuario usuario = criarUsuario(faker, endereco);
            usuarioRepository.save(usuario);
        }
    }

    protected Endereco criarEndereco(Faker faker) {
        Endereco endereco = new Endereco();
        endereco.setCep(SeederDataGenerator.gerarCepValido());
        endereco.setRua(faker.address().streetName());
        endereco.setEstado("PE");
        endereco.setCidade("Garanhuns");
        endereco.setNumero(faker.number().numberBetween(1, 1000));
        endereco.setBairro(SeederDataGenerator.gerarBairro());
        return endereco;
    }

    protected Usuario criarUsuario(Faker faker, Endereco endereco) {
        Usuario usuario = new Usuario();
        usuario.setNome(faker.name().fullName());
        usuario.setEmail(faker.internet().emailAddress());
        usuario.setTelefone(SeederDataGenerator.gerarCelularPtBr());
        usuario.setCpf(SeederDataGenerator.gerarCpfValido());
        usuario.setEndereco(endereco);
        return usuario;
    }
}
