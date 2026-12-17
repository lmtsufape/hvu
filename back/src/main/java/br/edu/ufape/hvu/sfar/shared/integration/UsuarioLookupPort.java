package br.edu.ufape.hvu.sfar.shared.integration;

/**
 * Porta ACL da SFAR para checagem de unicidade na tabela compartilhada {@code usuario}
 * (herança JOINED com Tutor, Medico, Secretario, Patologista, AdminLapa e Farmaceutico),
 * prevenindo colisões de {@code user_id}, e-mail ou CPF entre perfis distintos.
 */
public interface UsuarioLookupPort {

    boolean existePorUserId(String userId);

    boolean existePorEmail(String email);

    boolean existePorEmailExcluindoId(String email, long excluirUsuarioId);

    boolean existePorCpf(String cpf);
}
