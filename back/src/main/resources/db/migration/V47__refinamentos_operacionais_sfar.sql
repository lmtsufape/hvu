-- ============================================================================
-- Migration V47: Refinamentos operacionais SFAR (validação com o farmacêutico)
-- 1. Suporte a períodos em sfar_feriado (data..data_fim) e edição livre de datas
-- 2. Dados estruturados opcionais de paciente avulso em sfar_solicitacao
-- 3. Data/hora da ocorrência retroativa em solicitações de contingência
-- ============================================================================

ALTER TABLE sfar_feriado
    ADD COLUMN IF NOT EXISTS data_fim DATE;

UPDATE sfar_feriado
SET data_fim = data
WHERE data_fim IS NULL;

ALTER TABLE sfar_feriado
    ALTER COLUMN data_fim SET NOT NULL;

ALTER TABLE sfar_feriado
    DROP CONSTRAINT IF EXISTS uq_sfar_feriado_data;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'ck_sfar_feriado_periodo'
          AND conrelid = 'public.sfar_feriado'::regclass
    ) THEN
        ALTER TABLE sfar_feriado
            ADD CONSTRAINT ck_sfar_feriado_periodo CHECK (data_fim >= data);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_sfar_feriado_periodo
    ON sfar_feriado (data, data_fim);

ALTER TABLE sfar_solicitacao
    ADD COLUMN IF NOT EXISTS paciente_avulso_dados TEXT,
    ADD COLUMN IF NOT EXISTS data_hora_ocorrencia TIMESTAMP;
