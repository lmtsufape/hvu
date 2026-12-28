-- V48: Controle fracionado de volume/conteudo por frasco/ampola na SFAR
--      e persistencia do valor_inicial configurado em contador_prontuario.

-- 1. Produto: metadados opcionais de fracionamento (retrocompativel: padrao FALSE)
ALTER TABLE produto
    ADD COLUMN IF NOT EXISTS fracionavel BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS conteudo_por_unidade NUMERIC(12, 3),
    ADD COLUMN IF NOT EXISTS unidade_conteudo VARCHAR(30);

ALTER TABLE produto
    DROP CONSTRAINT IF EXISTS ck_produto_fracionamento;

ALTER TABLE produto
    ADD CONSTRAINT ck_produto_fracionamento CHECK (
        (fracionavel = FALSE AND conteudo_por_unidade IS NULL AND unidade_conteudo IS NULL)
        OR (fracionavel = TRUE AND conteudo_por_unidade IS NOT NULL AND conteudo_por_unidade > 0 AND unidade_conteudo IS NOT NULL AND LENGTH(TRIM(unidade_conteudo)) > 0)
    );

-- 2. Lote: snapshot do conteudo por unidade (ex.: 10 mL/frasco) e saldo restante no frasco aberto
ALTER TABLE sfar_lote
    ADD COLUMN IF NOT EXISTS conteudo_por_unidade NUMERIC(12, 3),
    ADD COLUMN IF NOT EXISTS unidade_conteudo VARCHAR(30),
    ADD COLUMN IF NOT EXISTS conteudo_aberto_atual NUMERIC(12, 3) NOT NULL DEFAULT 0;

ALTER TABLE sfar_lote
    DROP CONSTRAINT IF EXISTS ck_sfar_lote_fracionamento;

ALTER TABLE sfar_lote
    ADD CONSTRAINT ck_sfar_lote_fracionamento CHECK (
        (conteudo_por_unidade IS NULL AND conteudo_aberto_atual = 0)
        OR (conteudo_por_unidade IS NOT NULL AND conteudo_por_unidade > 0
            AND conteudo_aberto_atual >= 0 AND conteudo_aberto_atual < conteudo_por_unidade)
    );

-- 3. Movimentacao de estoque: quantidades/saldos decimais (lossless para registros inteiros existentes)
ALTER TABLE sfar_movimentacao_estoque
    ALTER COLUMN quantidade TYPE NUMERIC(12, 3) USING quantidade::NUMERIC(12, 3),
    ALTER COLUMN saldo_anterior TYPE NUMERIC(12, 3) USING saldo_anterior::NUMERIC(12, 3),
    ALTER COLUMN saldo_posterior TYPE NUMERIC(12, 3) USING saldo_posterior::NUMERIC(12, 3),
    ADD COLUMN IF NOT EXISTS unidade_movimentada VARCHAR(30);

-- 4. Solicitacoes, dispensacoes, reservas, modelos de kit e devolucoes: quantidades decimais
ALTER TABLE sfar_item_solicitacao
    ALTER COLUMN quantidade_solicitada TYPE NUMERIC(12, 3) USING quantidade_solicitada::NUMERIC(12, 3),
    ALTER COLUMN quantidade_dispensada TYPE NUMERIC(12, 3) USING quantidade_dispensada::NUMERIC(12, 3),
    ALTER COLUMN quantidade_devolvida TYPE NUMERIC(12, 3) USING quantidade_devolvida::NUMERIC(12, 3),
    ALTER COLUMN quantidade_descartada TYPE NUMERIC(12, 3) USING quantidade_descartada::NUMERIC(12, 3);

ALTER TABLE sfar_dispensacao_item
    ALTER COLUMN quantidade_dispensada TYPE NUMERIC(12, 3) USING quantidade_dispensada::NUMERIC(12, 3);

ALTER TABLE sfar_reserva_kit_item
    ALTER COLUMN quantidade_reservada TYPE NUMERIC(12, 3) USING quantidade_reservada::NUMERIC(12, 3);

ALTER TABLE sfar_modelo_kit_item
    ALTER COLUMN quantidade_padrao TYPE NUMERIC(12, 3) USING quantidade_padrao::NUMERIC(12, 3);

ALTER TABLE sfar_devolucao_item_medico
    ALTER COLUMN quantidade_informada TYPE NUMERIC(12, 3) USING quantidade_informada::NUMERIC(12, 3);

ALTER TABLE sfar_conferencia_devolucao_item
    ALTER COLUMN quantidade TYPE NUMERIC(12, 3) USING quantidade::NUMERIC(12, 3);

-- 5. Contador de prontuario: persistir o valor inicial configurado pelo secretario
ALTER TABLE contador_prontuario
    ADD COLUMN IF NOT EXISTS valor_inicial INTEGER;
