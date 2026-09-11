SET SEARCH_PATH TO proyecto;

-- =====================================================
-- Permisos y mapeo Rol <-> Permiso (idempotente)
-- =====================================================
-- Nota: la autorización de la app es por rol (hasAnyRole). Estas tablas son
-- metadata para el CRUD de /api/permiso/v1 y la relación Rol<->Permiso; no se
-- consultan al decidir el acceso a los endpoints.

-- UNIQUE en permiso.nombre (necesario para el ON CONFLICT (nombre) de abajo)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'uq_permiso_nombre'
          AND conrelid = 'proyecto.permiso'::regclass
    ) THEN
        ALTER TABLE permiso ADD CONSTRAINT uq_permiso_nombre UNIQUE (nombre);
    END IF;
END $$;

-- =====================================================
-- Catálogo de permisos
-- =====================================================
INSERT INTO permiso (nombre, categoria) VALUES
    ('ESTUDIANTE_LEER',      'ESTUDIANTE'),
    ('ESTUDIANTE_CREAR',     'ESTUDIANTE'),
    ('ESTUDIANTE_EDITAR',    'ESTUDIANTE'),
    ('ESTUDIANTE_ELIMINAR',  'ESTUDIANTE'),
    ('INSTANCIA_LEER',       'INSTANCIA'),
    ('INSTANCIA_CREAR',      'INSTANCIA'),
    ('INSTANCIA_EDITAR',     'INSTANCIA'),
    ('INSTANCIA_ELIMINAR',   'INSTANCIA'),
    ('RECORDATORIO_GESTION', 'RECORDATORIO'),
    ('CATALOGO_GESTION',     'CATALOGO'),
    ('REPORTE_VER',          'REPORTE')
ON CONFLICT (nombre) DO NOTHING;

-- =====================================================
-- Mapeo Rol <-> Permiso
-- =====================================================
-- ADMIN y FUNCIONARIO: todos los permisos
INSERT INTO rol_permiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso
FROM roles r
CROSS JOIN permiso p
WHERE r.nombre IN ('ADMIN', 'FUNCIONARIO')
ON CONFLICT (id_rol, id_permiso) DO NOTHING;

-- ESTUDIANTE: solo permisos de lectura (_LEER)
INSERT INTO rol_permiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso
FROM roles r
JOIN permiso p ON p.nombre LIKE '%\_LEER'
WHERE r.nombre = 'ESTUDIANTE'
ON CONFLICT (id_rol, id_permiso) DO NOTHING;
