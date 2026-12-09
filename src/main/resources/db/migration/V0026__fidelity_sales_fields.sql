DO $$
BEGIN
    IF to_regclass('public.conta_fidelidade') IS NOT NULL
       AND to_regclass('public.tb_conta_fidelidade') IS NULL THEN
        ALTER TABLE conta_fidelidade RENAME TO tb_conta_fidelidade;
    END IF;
END $$;

ALTER TABLE tb_conta_fidelidade
    ALTER COLUMN pontos_acumulados SET DEFAULT 0,
    ALTER COLUMN pontos_acumulados SET NOT NULL;
ALTER TABLE tb_conta_fidelidade ADD COLUMN IF NOT EXISTS ultima_compra_em date;
ALTER TABLE tb_conta_fidelidade ADD COLUMN IF NOT EXISTS version bigint NOT NULL DEFAULT 0;
UPDATE tb_conta_fidelidade SET ultima_compra_em = COALESCE(ultima_compra_em, CURRENT_DATE);
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_conta_fidelidade_pontos'
    ) THEN
        ALTER TABLE tb_conta_fidelidade
            ADD CONSTRAINT ck_conta_fidelidade_pontos CHECK (pontos_acumulados BETWEEN 0 AND 100);
    END IF;
END $$;

ALTER TABLE tb_movimento_pontos ADD COLUMN IF NOT EXISTS pedido_id bigint;
CREATE UNIQUE INDEX IF NOT EXISTS ux_movimento_pontos_pedido_credito
    ON tb_movimento_pontos (pedido_id) WHERE pedido_id IS NOT NULL AND tipo = 'CREDITO';
CREATE INDEX IF NOT EXISTS ix_item_pedido_pedido_produto ON tb_item_pedido (pedido_id, produto_id);

ALTER TABLE tb_campanha_fidelidade ADD COLUMN IF NOT EXISTS classe_minima varchar(30) NOT NULL DEFAULT 'PRATA';
ALTER TABLE tb_campanha_fidelidade ADD COLUMN IF NOT EXISTS data_inicio date NOT NULL DEFAULT CURRENT_DATE;
ALTER TABLE tb_campanha_fidelidade ADD COLUMN IF NOT EXISTS data_fim date NOT NULL DEFAULT CURRENT_DATE;
ALTER TABLE tb_campanha_fidelidade ADD COLUMN IF NOT EXISTS ativa boolean NOT NULL DEFAULT true;
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_campanha_fidelidade_desconto'
    ) THEN
        ALTER TABLE tb_campanha_fidelidade
            ADD CONSTRAINT ck_campanha_fidelidade_desconto CHECK (desconto BETWEEN 0 AND 0.50);
    END IF;
END $$;

ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS data_hora_entrega timestamp;
ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS subtotal numeric(12,2) NOT NULL DEFAULT 0;
ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS percentual_desconto numeric(5,4) NOT NULL DEFAULT 0;
ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS valor_desconto numeric(12,2) NOT NULL DEFAULT 0;
ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS valor_total numeric(12,2) NOT NULL DEFAULT 0;
ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS origem_desconto varchar(20) NOT NULL DEFAULT 'NENHUM';
ALTER TABLE tb_pedido ADD COLUMN IF NOT EXISTS campanha_fidelidade_id bigint;
UPDATE tb_pedido SET data_hora_entrega = data_hora::timestamp WHERE status = 'ENTREGUE' AND data_hora_entrega IS NULL;
CREATE INDEX IF NOT EXISTS ix_pedido_status_unidade_entrega ON tb_pedido(status, unidade_id, data_hora_entrega);
