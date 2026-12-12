-- Módulo SFAR — Slices 4 e 5 (EP07 + EP08): Solicitações Especiais (Controlados, Contingência, Kits Cirúrgicos),
-- Modelos Padronizados de Kit, Reservas de Kit, Devolução pelo Médico e Conferência de Devolução.
-- Migration incremental e retrocompatível para PostgreSQL 16 (ddl-auto: validate).

ALTER TABLE sfar_solicitacao
    ADD COLUMN IF NOT EXISTS motivo_contingencia VARCHAR(120),
    ADD COLUMN IF NOT EXISTS contingencia_regularizada BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS contingencia_regularizada_em TIMESTAMP,
    ADD COLUMN IF NOT EXISTS observacao_regularizacao TEXT,
    ADD COLUMN IF NOT EXISTS urgencia_kit BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS justificativa_urgencia_kit VARCHAR(500),
    ADD COLUMN IF NOT EXISTS urgencia_kit_autorizada BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS justificativa_devolucao_excepcional VARCHAR(500),
    ADD COLUMN IF NOT EXISTS data_devolucao_medico TIMESTAMP,
    ADD COLUMN IF NOT EXISTS tipo_devolucao VARCHAR(40),
    ADD COLUMN IF NOT EXISTS motivo_devolucao VARCHAR(500),
    ADD COLUMN IF NOT EXISTS observacoes_devolucao TEXT;

CREATE TABLE IF NOT EXISTS sfar_reserva_kit_item (
    id BIGSERIAL PRIMARY KEY,
    item_solicitacao_id BIGINT NOT NULL REFERENCES sfar_item_solicitacao(id) ON DELETE CASCADE,
    lote_id BIGINT NOT NULL REFERENCES sfar_lote(id),
    farmaceutico_id BIGINT NOT NULL REFERENCES farmaceutico(id),
    quantidade_reservada INTEGER NOT NULL CHECK (quantidade_reservada > 0),
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    data_reserva TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    liberada_em TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sfar_modelo_kit (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(160) NOT NULL UNIQUE,
    descricao VARCHAR(500),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sfar_modelo_kit_item (
    id BIGSERIAL PRIMARY KEY,
    modelo_kit_id BIGINT NOT NULL REFERENCES sfar_modelo_kit(id) ON DELETE CASCADE,
    produto_id BIGINT NOT NULL REFERENCES produto(id),
    quantidade_padrao INTEGER NOT NULL CHECK (quantidade_padrao > 0),
    observacao VARCHAR(300),
    CONSTRAINT uq_sfar_modelo_kit_produto UNIQUE (modelo_kit_id, produto_id)
);

CREATE TABLE IF NOT EXISTS sfar_devolucao_item_medico (
    id BIGSERIAL PRIMARY KEY,
    solicitacao_id BIGINT NOT NULL REFERENCES sfar_solicitacao(id) ON DELETE CASCADE,
    item_solicitacao_id BIGINT NOT NULL REFERENCES sfar_item_solicitacao(id) ON DELETE CASCADE,
    lote_id BIGINT NOT NULL REFERENCES sfar_lote(id),
    quantidade_informada INTEGER NOT NULL CHECK (quantidade_informada > 0),
    observacao VARCHAR(500),
    conferido BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sfar_conferencia_devolucao_item (
    id BIGSERIAL PRIMARY KEY,
    item_solicitacao_id BIGINT NOT NULL REFERENCES sfar_item_solicitacao(id) ON DELETE CASCADE,
    lote_id BIGINT NOT NULL REFERENCES sfar_lote(id),
    farmaceutico_id BIGINT NOT NULL REFERENCES farmaceutico(id),
    data_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    destinacao VARCHAR(40) NOT NULL,
    quantidade INTEGER NOT NULL CHECK (quantidade > 0),
    numero_receituario VARCHAR(120),
    justificativa VARCHAR(500),
    reintegrado_ao_estoque BOOLEAN NOT NULL DEFAULT FALSE,
    regularizado_no_prazo BOOLEAN NOT NULL DEFAULT TRUE,
    observacao TEXT
);

CREATE INDEX IF NOT EXISTS idx_sfar_sol_contingencia_pendencia
    ON sfar_solicitacao (medico_id, contingencia, contingencia_regularizada, prazo_regularizacao_contingencia);

CREATE INDEX IF NOT EXISTS idx_sfar_sol_kit_devolucao
    ON sfar_solicitacao (medico_id, categoria, status, data_limite_devolucao_kit);

CREATE INDEX IF NOT EXISTS idx_sfar_reserva_kit_item_ativa
    ON sfar_reserva_kit_item (item_solicitacao_id, ativa);

CREATE INDEX IF NOT EXISTS idx_sfar_dev_medico_sol
    ON sfar_devolucao_item_medico (solicitacao_id, conferido);

CREATE INDEX IF NOT EXISTS idx_sfar_conf_dev_data_dest
    ON sfar_conferencia_devolucao_item (data_registro DESC, destinacao);

CREATE INDEX IF NOT EXISTS idx_sfar_conf_dev_item
    ON sfar_conferencia_devolucao_item (item_solicitacao_id, lote_id);
