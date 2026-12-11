-- AUTH-05: un rol explícito por cuenta y roles del sistema protegidos.
-- Ejecutar con ON_ERROR_STOP=1. No cambia hashes ni versiones de credenciales.
BEGIN;
SET LOCAL search_path TO proyecto;

-- No resolver por azar dos roles que se diferencian solo por espacios/mayúsculas.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM roles GROUP BY upper(btrim(nombre)) HAVING count(*) > 1) THEN
        RAISE EXCEPTION 'Hay nombres de rol duplicados al normalizar. Resolverlos antes de migrar.';
    END IF;
END $$;

UPDATE roles SET nombre = upper(btrim(nombre))
WHERE upper(btrim(nombre)) IN ('ADMIN', 'FUNCIONARIO', 'ESTUDIANTE', 'INVITADO')
  AND nombre IS DISTINCT FROM upper(btrim(nombre));

CREATE UNIQUE INDEX IF NOT EXISTS uq_roles_nombre_normalizado ON roles (upper(btrim(nombre)));

INSERT INTO roles (nombre, activo) VALUES
    ('ADMIN', true), ('FUNCIONARIO', true), ('ESTUDIANTE', true), ('INVITADO', true)
ON CONFLICT (nombre) DO NOTHING;

-- No reactivar privilegios existentes de forma implícita.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM roles
               WHERE nombre IN ('ADMIN', 'FUNCIONARIO', 'ESTUDIANTE', 'INVITADO') AND activo IS NOT TRUE) THEN
        RAISE EXCEPTION 'Hay roles del sistema inactivos. Revisar su estado explícitamente antes de migrar.';
    END IF;
END $$;

-- Conserva toda asignación existente. Solo completa las cuentas sin rol:
-- una ficha de estudiante determina ESTUDIANTE; las demás reciben INVITADO.
UPDATE usuarios u SET id_rol = r.id_rol
FROM roles r
WHERE u.id_rol IS NULL AND r.nombre = CASE
    WHEN EXISTS (SELECT 1 FROM estudiantes e WHERE e.id_estudiante = u.id_usuario)
        THEN 'ESTUDIANTE' ELSE 'INVITADO' END;

ALTER TABLE usuarios ALTER COLUMN id_rol SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conname = 'ck_roles_sistema_activos' AND conrelid = 'proyecto.roles'::regclass) THEN
        ALTER TABLE roles ADD CONSTRAINT ck_roles_sistema_activos CHECK (
            upper(btrim(nombre)) NOT IN ('ADMIN', 'FUNCIONARIO', 'ESTUDIANTE', 'INVITADO')
            OR (activo IS TRUE AND nombre = upper(btrim(nombre)))
        );
    END IF;
END $$;

CREATE OR REPLACE FUNCTION proyecto.proteger_rol_sistema() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.nombre IN ('ADMIN', 'FUNCIONARIO', 'ESTUDIANTE', 'INVITADO') THEN
        IF TG_OP = 'DELETE' THEN
            RAISE EXCEPTION 'No se puede eliminar un rol del sistema.' USING ERRCODE = '23514';
        END IF;
        IF NEW.id_rol IS DISTINCT FROM OLD.id_rol OR NEW.nombre IS DISTINCT FROM OLD.nombre
           OR NEW.activo IS NOT TRUE THEN
            RAISE EXCEPTION 'No se puede modificar la identidad ni desactivar un rol del sistema.' USING ERRCODE = '23514';
        END IF;
    END IF;
    IF TG_OP = 'DELETE' THEN RETURN OLD; END IF;
    RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS proteger_rol_sistema ON roles;
CREATE TRIGGER proteger_rol_sistema BEFORE UPDATE OR DELETE ON roles
FOR EACH ROW EXECUTE FUNCTION proyecto.proteger_rol_sistema();
COMMIT;
