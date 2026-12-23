-- EST-04: normalizar cédulas formateadas al formato canónico de solo dígitos.
-- Transaccional e idempotente. Ejecutar con ON_ERROR_STOP=1.
BEGIN;
SET LOCAL search_path TO proyecto;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM (
            SELECT regexp_replace(cedula, '[^0-9]', '', 'g') AS cedula_norm
            FROM usuarios
            WHERE cedula ~ '^[0-9.\-\s]+$'
              AND regexp_replace(cedula, '[^0-9]', '', 'g') <> ''
        ) AS norm
        GROUP BY cedula_norm
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Existen cédulas que colisionan al normalizar a solo dígitos. Resolver duplicados antes de migrar.';
    END IF;
END $$;

UPDATE usuarios
SET cedula = regexp_replace(cedula, '[^0-9]', '', 'g')
WHERE cedula ~ '^[0-9.\-\s]+$'
  AND regexp_replace(cedula, '[^0-9]', '', 'g') <> ''
  AND cedula IS DISTINCT FROM regexp_replace(cedula, '[^0-9]', '', 'g');

COMMIT;
