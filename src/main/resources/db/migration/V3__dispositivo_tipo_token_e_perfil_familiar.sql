-- RENOMEIE o V99 para o próximo número livre de src/main/resources/db/migration
-- (ex.: se o último é V6__algo.sql, use V7__dispositivo_tipo_token_e_perfil_familiar.sql).
-- Escrita para poder rodar mesmo que o Hibernate (ddl-auto=update) já tenha criado a coluna.

-- 1) Patch de push: tipo do código do aparelho (FID ou FCM). Linhas antigas ficam NULL (= FCM).
ALTER TABLE dispositivo ADD COLUMN IF NOT EXISTS tipo_token VARCHAR(10);

-- 2) Perfil FAMILIAR em usuario.tipo_perfil (remove qualquer CHECK antigo e recria com os 3 valores).
DO $$
DECLARE c record;
BEGIN
    FOR c IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'usuario'::regclass
          AND contype = 'c'
          AND pg_get_constraintdef(oid) ILIKE '%tipo_perfil%'
    LOOP
        EXECUTE format('ALTER TABLE usuario DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;

ALTER TABLE usuario
    ADD CONSTRAINT usuario_tipo_perfil_check
    CHECK (tipo_perfil IN ('IDOSO', 'CUIDADOR', 'FAMILIAR'));
