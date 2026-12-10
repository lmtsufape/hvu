-- Estruturação inicial do módulo SFAR (Farmácia Hospitalar) e evolução do catálogo
-- Retrocompatível com V35 (produto), V36 (produto.ativo) e V37 (fornecedor)

CREATE TABLE IF NOT EXISTS farmaceutico (
    id BIGINT PRIMARY KEY,
    crf VARCHAR(30) NOT NULL,
    CONSTRAINT fk_farmaceutico_usuario FOREIGN KEY (id) REFERENCES usuario (id),
    CONSTRAINT uk_farmaceutico_crf UNIQUE (crf)
);

ALTER TABLE produto
    ADD COLUMN IF NOT EXISTS controle_especial BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS exige_receituario BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS estoque_minimo INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS estoque_maximo INTEGER;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'ck_produto_estoque_minimo'
          AND conrelid = 'public.produto'::regclass
    ) THEN
        ALTER TABLE produto
            ADD CONSTRAINT ck_produto_estoque_minimo CHECK (estoque_minimo >= 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'ck_produto_estoque_maximo'
          AND conrelid = 'public.produto'::regclass
    ) THEN
        ALTER TABLE produto
            ADD CONSTRAINT ck_produto_estoque_maximo CHECK (estoque_maximo IS NULL OR estoque_maximo >= 0);
    END IF;
END $$;

ALTER TABLE fornecedor
    ADD COLUMN IF NOT EXISTS nome_fantasia VARCHAR(255);
