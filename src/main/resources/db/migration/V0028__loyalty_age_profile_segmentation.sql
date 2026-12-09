ALTER TABLE tb_cliente
    ADD COLUMN IF NOT EXISTS perfil varchar(80);

ALTER TABLE tb_campanha_fidelidade
    ADD COLUMN IF NOT EXISTS idade_minima integer,
    ADD COLUMN IF NOT EXISTS idade_maxima integer,
    ADD COLUMN IF NOT EXISTS perfil_cliente varchar(80);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_campanha_fidelidade_idade'
    ) THEN
        ALTER TABLE tb_campanha_fidelidade
            ADD CONSTRAINT ck_campanha_fidelidade_idade
            CHECK (idade_minima IS NULL OR idade_maxima IS NULL OR idade_minima <= idade_maxima);
    END IF;
END $$;
