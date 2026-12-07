SET SEARCH_PATH TO proyecto;

-- AUTH-02: la versión persiste al reiniciar y se compara con cada JWT.
-- No modifica contraseñas ni elimina registros. Re-ejecutable en bases existentes.
ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS version_credenciales BIGINT NOT NULL DEFAULT 0;
