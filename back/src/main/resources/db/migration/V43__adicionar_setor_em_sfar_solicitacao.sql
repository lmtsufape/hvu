-- ============================================================================
-- Migration V43: Adiciona coluna setor em sfar_solicitacao (SFAR)
-- Retrocompatível com PostgreSQL em produção (ADD COLUMN IF NOT EXISTS)
-- ============================================================================

ALTER TABLE sfar_solicitacao
    ADD COLUMN IF NOT EXISTS setor VARCHAR(120);

CREATE INDEX IF NOT EXISTS idx_sfar_sol_setor
    ON sfar_solicitacao (setor);
