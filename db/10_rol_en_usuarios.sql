SET SEARCH_PATH TO proyecto;

-- =====================================================
-- El rol pasa de estudiantes a usuarios.
--
-- Antes id_rol vivía en la tabla hija 'estudiantes', así que el único modo de
-- tener un ADMIN era darle una ficha de estudiante falsa; ese estudiante falso
-- aparecía después en GET /api/estudiante/v1. Ahora cualquier usuario tiene rol
-- y 'estudiantes' vuelve a contener solo estudiantes reales.
--
-- Re-ejecutable: seguro sobre una base ya migrada.
-- =====================================================

ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS id_rol BIGINT;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_usuario_rol') THEN
        ALTER TABLE usuarios
            ADD CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES roles (id_rol);
    END IF;
END $$;

-- 1) Se conserva el rol que cada usuario ya tenía a través de su ficha de estudiante
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'proyecto'
                 AND table_name = 'estudiantes'
                 AND column_name = 'id_rol') THEN
        UPDATE usuarios u
           SET id_rol = e.id_rol
          FROM estudiantes e
         WHERE e.id_estudiante = u.id_usuario
           AND e.id_rol IS NOT NULL
           AND u.id_rol IS NULL;

        ALTER TABLE estudiantes DROP COLUMN id_rol;
    END IF;
END $$;

-- 2) Los usuarios sin ficha eran FUNCIONARIO por descarte en UsuarioPrincipal.
--    Hay que dejarlo explícito: si id_rol queda NULL pasan a resolverse como
--    ESTUDIANTE y pierden permisos.
UPDATE usuarios u
   SET id_rol = r.id_rol
  FROM roles r
 WHERE r.nombre = 'FUNCIONARIO'
   AND u.id_rol IS NULL
   AND NOT EXISTS (SELECT 1 FROM estudiantes e WHERE e.id_estudiante = u.id_usuario);

-- 3) Quien no es estudiante deja de tener ficha de estudiante, siempre que no
--    haya nada colgado de ella (teléfonos, instancias o archivos).
DELETE FROM estudiantes e
 WHERE e.id_estudiante IN (SELECT u.id_usuario
                             FROM usuarios u
                             JOIN roles r ON r.id_rol = u.id_rol
                            WHERE r.nombre IN ('ADMIN', 'FUNCIONARIO'))
   AND NOT EXISTS (SELECT 1 FROM telefonos t WHERE t.id_estudiante = e.id_estudiante)
   AND NOT EXISTS (SELECT 1 FROM instancia i WHERE i.id_estudiante = e.id_estudiante)
   AND NOT EXISTS (SELECT 1 FROM archivos a WHERE a.id_estudiante = e.id_estudiante);

-- Verificación: cada usuario con su rol, y si es o no estudiante
SELECT u.id_usuario, u.email, COALESCE(r.nombre, 'ESTUDIANTE (por defecto)') AS rol,
       (e.id_estudiante IS NOT NULL) AS es_estudiante
FROM usuarios u
LEFT JOIN roles r ON r.id_rol = u.id_rol
LEFT JOIN estudiantes e ON e.id_estudiante = u.id_usuario
ORDER BY u.id_usuario;
