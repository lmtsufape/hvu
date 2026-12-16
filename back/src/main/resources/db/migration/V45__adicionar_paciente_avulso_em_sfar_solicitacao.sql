-- ============================================================================
-- Migration V45: Adiciona campo opcional paciente_avulso em sfar_solicitacao
-- Permite registrar identificação livre de paciente/caso (ex.: necropsia,
-- animal sem tutor/prontuário) sem poluir ou duplicar registros de animal/tutor no HVU.
-- ============================================================================

ALTER TABLE sfar_solicitacao
    ADD COLUMN IF NOT EXISTS paciente_avulso VARCHAR(180);
