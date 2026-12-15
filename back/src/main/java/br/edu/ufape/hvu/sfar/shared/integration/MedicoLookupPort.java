package br.edu.ufape.hvu.sfar.shared.integration;

import java.util.List;
import java.util.Optional;
import br.edu.ufape.hvu.model.Medico;

public interface MedicoLookupPort {
    Optional<MedicoResumoSfar> buscarPorId(long medicoId);

    Optional<MedicoResumoSfar> buscarPorUserId(String userId);

    Optional<Medico> buscarEntidadePorUserId(String userId);

    Optional<Medico> buscarEntidadePorId(long medicoId);

    List<MedicoResumoSfar> listarTodos();

    List<Medico> listarEntidadesAtivas();

    boolean existeEmailEmUso(String email);

    boolean existeCpfEmUso(String cpf);

    boolean existeCrmvEmUso(String crmv);

    Medico salvar(Medico medico);
}
