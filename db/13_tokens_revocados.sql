-- AUTH-04: revocaciones compartidas y persistentes, sin almacenar JWT ni jti en claro.
BEGIN;
CREATE TABLE IF NOT EXISTS proyecto.tokens_revocados (
    jti_hash VARCHAR(64) PRIMARY KEY,
    expiracion TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_tokens_revocados_hash CHECK (jti_hash ~ '^[0-9a-f]{64}$')
);
CREATE INDEX IF NOT EXISTS idx_tokens_revocados_expiracion
    ON proyecto.tokens_revocados (expiracion);
COMMIT;
