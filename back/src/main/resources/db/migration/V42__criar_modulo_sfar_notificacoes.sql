-- Módulo SFAR — Slice 6 (EP09): Central de Notificações e Alertas Automáticos
-- Migration incremental e retrocompatível para PostgreSQL 16 (ddl-auto: validate).

CREATE TABLE IF NOT EXISTS sfar_notificacao (
    id BIGSERIAL PRIMARY KEY,
    destinatario_id BIGINT NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    data_criacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    titulo VARCHAR(180) NOT NULL,
    mensagem TEXT NOT NULL,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    lida_em TIMESTAMP,
    tipo_referencia VARCHAR(40) NOT NULL,
    referencia_id BIGINT
);

CREATE INDEX IF NOT EXISTS idx_sfar_notif_dest_lida_data
    ON sfar_notificacao (destinatario_id, lida, data_criacao DESC);

CREATE INDEX IF NOT EXISTS idx_sfar_notif_dedup
    ON sfar_notificacao (destinatario_id, tipo_referencia, referencia_id, lida);
