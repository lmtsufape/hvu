CREATE TABLE IF NOT EXISTS produto (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(255) NOT NULL,
    nome VARCHAR(255) NOT NULL,
    descricao VARCHAR(1000),
    categoria VARCHAR(255) NOT NULL,
    unidade_medida VARCHAR(255) NOT NULL,
    valor_unitario DOUBLE PRECISION NOT NULL CHECK (valor_unitario >= 0),
    documento_registro VARCHAR(255),
    CONSTRAINT uk_produto_codigo UNIQUE (codigo)
);
