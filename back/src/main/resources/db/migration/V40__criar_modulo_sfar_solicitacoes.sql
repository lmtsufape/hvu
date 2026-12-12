-- Módulo SFAR — Slice 3 (EP05 + EP06): Solicitações de Materiais, Dispensação FEFO, Histórico e Controle de Prazos
-- Migration incremental e retrocompatível para PostgreSQL 16 (ddl-auto: validate).

CREATE TABLE IF NOT EXISTS sfar_protocolo_contador (
    ano INTEGER PRIMARY KEY,
    ultimo_numero INTEGER NOT NULL DEFAULT 0 CHECK (ultimo_numero >= 0)
);

CREATE TABLE IF NOT EXISTS sfar_solicitacao (
    id BIGSERIAL PRIMARY KEY,
    numero_protocolo VARCHAR(40) NOT NULL UNIQUE,
    medico_id BIGINT NOT NULL REFERENCES medico(id),
    farmaceutico_id BIGINT REFERENCES farmaceutico(id),
    animal_id BIGINT REFERENCES animal(id),
    categoria VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    contingencia BOOLEAN NOT NULL DEFAULT FALSE,
    justificativa_contingencia TEXT,
    prazo_regularizacao_contingencia TIMESTAMP,
    data_criacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_procedimento TIMESTAMP,
    prazo_montagem TIMESTAMP,
    data_limite_retirada TIMESTAMP,
    data_limite_devolucao_kit TIMESTAMP,
    prorrogacoes_retirada INTEGER NOT NULL DEFAULT 0 CHECK (prorrogacoes_retirada >= 0),
    justificativa_prorrogacao VARCHAR(500),
    entregue_em TIMESTAMP,
    confirmado_recebimento_em TIMESTAMP,
    fora_expediente BOOLEAN NOT NULL DEFAULT FALSE,
    justificativa_fora_expediente VARCHAR(500),
    alerta_reserva_pessoal BOOLEAN NOT NULL DEFAULT FALSE,
    justificativa_reserva_pessoal VARCHAR(500),
    observacoes_medico TEXT,
    observacoes_farmaceutico TEXT,
    motivo_cancelamento VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS sfar_item_solicitacao (
    id BIGSERIAL PRIMARY KEY,
    solicitacao_id BIGINT NOT NULL REFERENCES sfar_solicitacao(id) ON DELETE CASCADE,
    produto_id BIGINT NOT NULL REFERENCES produto(id),
    quantidade_solicitada INTEGER NOT NULL CHECK (quantidade_solicitada > 0),
    quantidade_dispensada INTEGER NOT NULL DEFAULT 0 CHECK (quantidade_dispensada >= 0),
    quantidade_devolvida INTEGER NOT NULL DEFAULT 0 CHECK (quantidade_devolvida >= 0),
    quantidade_descartada INTEGER NOT NULL DEFAULT 0 CHECK (quantidade_descartada >= 0),
    observacao VARCHAR(500)
);

CREATE TABLE IF NOT EXISTS sfar_dispensacao_item (
    id BIGSERIAL PRIMARY KEY,
    item_solicitacao_id BIGINT NOT NULL REFERENCES sfar_item_solicitacao(id) ON DELETE CASCADE,
    lote_id BIGINT NOT NULL REFERENCES sfar_lote(id),
    farmaceutico_id BIGINT NOT NULL REFERENCES farmaceutico(id),
    quantidade_dispensada INTEGER NOT NULL CHECK (quantidade_dispensada > 0),
    data_dispensacao TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    numero_receituario VARCHAR(120),
    estornada BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS sfar_historico_solicitacao (
    id BIGSERIAL PRIMARY KEY,
    solicitacao_id BIGINT NOT NULL REFERENCES sfar_solicitacao(id) ON DELETE CASCADE,
    usuario_id BIGINT NOT NULL REFERENCES usuario(id),
    data_hora TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status_anterior VARCHAR(40),
    status_novo VARCHAR(40) NOT NULL,
    descricao VARCHAR(600) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sfar_sol_data_cat_status
    ON sfar_solicitacao (data_criacao DESC, categoria, status);

CREATE INDEX IF NOT EXISTS idx_sfar_sol_medico_status
    ON sfar_solicitacao (medico_id, status, data_criacao DESC);

CREATE INDEX IF NOT EXISTS idx_sfar_sol_limite_retirada
    ON sfar_solicitacao (status, data_limite_retirada);

CREATE INDEX IF NOT EXISTS idx_sfar_item_sol_produto
    ON sfar_item_solicitacao (solicitacao_id, produto_id);

CREATE INDEX IF NOT EXISTS idx_sfar_disp_item_lote
    ON sfar_dispensacao_item (item_solicitacao_id, lote_id);

CREATE INDEX IF NOT EXISTS idx_sfar_hist_sol_data
    ON sfar_historico_solicitacao (solicitacao_id, data_hora ASC);
