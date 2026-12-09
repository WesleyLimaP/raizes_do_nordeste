-- Keeps existing installations compatible with the original table name.
DO $$
BEGIN
    IF to_regclass('public.conta_fidelidade') IS NOT NULL
       AND to_regclass('public.tb_conta_fidelidade') IS NULL THEN
        ALTER TABLE conta_fidelidade RENAME TO tb_conta_fidelidade;
    END IF;
END $$;
