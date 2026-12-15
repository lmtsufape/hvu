-- ============================================================================
-- Migration V44: Autonomia Operacional do Módulo SFAR (Fase 5)
-- - Adiciona controle de ativação lógica em farmaceutico (sincronizado com Keycloak)
-- - Cria tabela singleton sfar_configuracao (expediente, prazos e alertas editáveis)
-- - Cria tabela sfar_feriado (feriados locais/estaduais e recessos UFAPE)
-- ============================================================================

ALTER TABLE farmaceutico
    ADD COLUMN IF NOT EXISTS ativo BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS sfar_configuracao (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    inicio_manha TIME NOT NULL DEFAULT '07:30:00',
    fim_manha TIME NOT NULL DEFAULT '12:00:00',
    inicio_tarde TIME NOT NULL DEFAULT '13:00:00',
    fim_tarde TIME NOT NULL DEFAULT '16:30:00',
    janela_kit_inicio TIME NOT NULL DEFAULT '08:30:00',
    janela_kit_fim TIME NOT NULL DEFAULT '15:00:00',
    dias_uteis_retirada INTEGER NOT NULL DEFAULT 4 CHECK (dias_uteis_retirada BETWEEN 1 AND 30),
    dias_uteis_prorrogacao_retirada INTEGER NOT NULL DEFAULT 4 CHECK (dias_uteis_prorrogacao_retirada BETWEEN 1 AND 30),
    horas_uteis_contingencia INTEGER NOT NULL DEFAULT 48 CHECK (horas_uteis_contingencia BETWEEN 12 AND 240),
    horas_antecedencia_kit INTEGER NOT NULL DEFAULT 24 CHECK (horas_antecedencia_kit BETWEEN 1 AND 168),
    dias_uteis_devolucao_kit INTEGER NOT NULL DEFAULT 3 CHECK (dias_uteis_devolucao_kit BETWEEN 1 AND 30),
    dias_alerta_vencimento INTEGER NOT NULL DEFAULT 60 CHECK (dias_alerta_vencimento BETWEEN 7 AND 365),
    dias_item_ocioso INTEGER NOT NULL DEFAULT 90 CHECK (dias_item_ocioso BETWEEN 15 AND 730),
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_por_id BIGINT REFERENCES farmaceutico(id)
);

INSERT INTO sfar_configuracao (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS sfar_feriado (
    id BIGSERIAL PRIMARY KEY,
    data DATE NOT NULL,
    descricao VARCHAR(160) NOT NULL,
    recorrente_anual BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    criado_por_id BIGINT REFERENCES farmaceutico(id),
    CONSTRAINT uq_sfar_feriado_data UNIQUE (data)
);

CREATE INDEX IF NOT EXISTS idx_sfar_feriado_data
    ON sfar_feriado (data);
