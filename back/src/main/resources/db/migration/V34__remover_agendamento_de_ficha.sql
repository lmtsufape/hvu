-- Backfill de segurança: para fichas legadas (anteriores à V28) sem medico_id,
-- preserva o médico da vaga associada ao agendamento antes de remover agendamento_id.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'ficha'
          AND column_name = 'agendamento_id'
    ) THEN
        UPDATE ficha f
        SET medico_id = v.medico_id
        FROM agendamento a
        JOIN vaga v ON v.agendamento_id = a.id
        WHERE f.agendamento_id = a.id
          AND f.medico_id IS NULL
          AND v.medico_id IS NOT NULL;
    END IF;
END $$;

ALTER TABLE ficha
    DROP CONSTRAINT IF EXISTS fk_ficha_agendamento;

DROP INDEX IF EXISTS idx_ficha_agendamento_id;

ALTER TABLE ficha
    DROP COLUMN IF EXISTS agendamento_id;
