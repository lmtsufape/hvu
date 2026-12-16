-- ============================================================================
-- Migration V46: Controle de escopo de acesso (Somente Farmácia vs HVU Completo)
-- Tabela isolada na SFAR (sem alterar a entidade legada medico) para permitir
-- que o farmacêutico defina se um solicitante visualiza apenas o módulo SFAR
-- (ocultando agendamentos/fichas no frontend) ou o HVU completo + SFAR.
-- ============================================================================

CREATE TABLE IF NOT EXISTS sfar_perfil_solicitante (
    medico_id BIGINT PRIMARY KEY REFERENCES medico(id) ON DELETE CASCADE,
    somente_farmacia BOOLEAN NOT NULL DEFAULT FALSE,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
