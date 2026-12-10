-- Módulo SFAR — Slice 2 (EP03 + EP04): Notas de Entrada (PDF), Lotes, Movimentações de Estoque e Acesso Físico
-- Migration incremental e retrocompatível para PostgreSQL 16 (ddl-auto: validate).

CREATE TABLE IF NOT EXISTS sfar_nota_entrada (
    id BIGSERIAL PRIMARY KEY,
    fornecedor_id BIGINT NOT NULL REFERENCES fornecedor(id),
    farmaceutico_id BIGINT NOT NULL REFERENCES farmaceutico(id),
    numero_nota_fiscal VARCHAR(60) NOT NULL,
    serie VARCHAR(20) NOT NULL DEFAULT '',
    data_emissao DATE NOT NULL,
    data_recebimento DATE NOT NULL,
    valor_total NUMERIC(12, 2) NOT NULL CHECK (valor_total >= 0),
    processo_vinculado VARCHAR(120),
    ateste_tecnico VARCHAR(255) NOT NULL,
    arquivo_pdf_path VARCHAR(500),
    arquivo_pdf_nome VARCHAR(255),
    observacao TEXT,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_sfar_nota_fornecedor_num_serie UNIQUE (fornecedor_id, numero_nota_fiscal, serie)
);

CREATE TABLE IF NOT EXISTS sfar_lote (
    id BIGSERIAL PRIMARY KEY,
    produto_id BIGINT NOT NULL REFERENCES produto(id),
    nota_entrada_id BIGINT REFERENCES sfar_nota_entrada(id),
    numero_lote VARCHAR(80) NOT NULL,
    fabricante VARCHAR(160) NOT NULL,
    data_fabricacao DATE,
    data_validade DATE NOT NULL,
    quantidade_inicial INTEGER NOT NULL CHECK (quantidade_inicial > 0),
    quantidade_atual INTEGER NOT NULL CHECK (quantidade_atual >= 0),
    valor_unitario_compra NUMERIC(12, 2) NOT NULL CHECK (valor_unitario_compra >= 0),
    localizacao_armazenamento VARCHAR(120),
    situacao VARCHAR(30) NOT NULL,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sfar_movimentacao_estoque (
    id BIGSERIAL PRIMARY KEY,
    lote_id BIGINT NOT NULL REFERENCES sfar_lote(id),
    produto_id BIGINT NOT NULL REFERENCES produto(id),
    usuario_id BIGINT NOT NULL REFERENCES usuario(id),
    data_hora TIMESTAMP NOT NULL,
    tipo_movimentacao VARCHAR(40) NOT NULL,
    quantidade INTEGER NOT NULL CHECK (quantidade > 0),
    saldo_anterior INTEGER NOT NULL CHECK (saldo_anterior >= 0),
    saldo_posterior INTEGER NOT NULL CHECK (saldo_posterior >= 0),
    motivo VARCHAR(255) NOT NULL,
    observacao TEXT,
    referencia_id BIGINT
);

CREATE TABLE IF NOT EXISTS sfar_acesso_fisico (
    id BIGSERIAL PRIMARY KEY,
    nome_visitante VARCHAR(255) NOT NULL,
    cpf VARCHAR(20) NOT NULL,
    data_hora_entrada TIMESTAMP NOT NULL,
    data_hora_saida TIMESTAMP,
    finalidade VARCHAR(255) NOT NULL,
    acompanhante VARCHAR(255) NOT NULL,
    farmaceutico_id BIGINT NOT NULL REFERENCES farmaceutico(id),
    observacao TEXT
);

CREATE INDEX IF NOT EXISTS idx_sfar_nota_recebimento_fornecedor
    ON sfar_nota_entrada (data_recebimento, fornecedor_id);

CREATE INDEX IF NOT EXISTS idx_sfar_lote_produto_situacao_validade
    ON sfar_lote (produto_id, situacao, data_validade);

CREATE INDEX IF NOT EXISTS idx_sfar_lote_validade_situacao
    ON sfar_lote (data_validade, situacao);

CREATE INDEX IF NOT EXISTS idx_sfar_mov_data_tipo_prod
    ON sfar_movimentacao_estoque (data_hora, tipo_movimentacao, produto_id);

CREATE INDEX IF NOT EXISTS idx_sfar_mov_lote_data
    ON sfar_movimentacao_estoque (lote_id, data_hora DESC);

CREATE INDEX IF NOT EXISTS idx_sfar_acesso_data_entrada
    ON sfar_acesso_fisico (data_hora_entrada DESC);
