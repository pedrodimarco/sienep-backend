-- =====================================================
-- db/97_demo_reset.sql
-- RESET TOTAL de la base para DEMO/video.
-- Re-ejecutable: deja la base EXACTAMENTE como un init fresco
-- (mismo estado que producen 01..07 + 99), sin importar qué se haya
-- creado durante ensayos (categorías, carreras, grupos, teléfonos,
-- archivos, usuarios/estudiantes extra, instancias/recordatorios con
-- cualquier código, etc).
--
-- Uso (antes de cada intento de grabación):
--   docker exec -i postgres_sienep psql -U sienep_user -d sienep -v ON_ERROR_STOP=1 -f - < db/97_demo_reset.sql
--   (o:  psql ... -f db/97_demo_reset.sql )
--
-- Por qué TRUNCATE total y no borrado selectivo:
--   cod_instancia / cod_recordatorio los define quien llama a la API
--   (InstanciaRequestDto / RecordatorioRequestDto), no hay ninguna
--   validación de rango en el backend. La vieja convención "demo usa
--   códigos >= 20000" era solo disciplina manual y no cubría carreras,
--   grupos, categorías, teléfonos, archivos ni usuarios/estudiantes
--   creados fuera de los 3 actores fijos. TRUNCATE ... RESTART IDENTITY
--   evita depender de esa convención y además deja los IDs deterministas
--   entre grabaciones.
-- =====================================================
SET search_path TO proyecto;

BEGIN;

-- ----------------------------------------------------------------------
-- 1) VACIADO TOTAL de todas las tablas del esquema (CASCADE por las FKs).
--    RESTART IDENTITY reinicia los BIGSERIAL para IDs deterministas.
-- ----------------------------------------------------------------------
TRUNCATE TABLE
  recordatorios,
  tipos_recordatorio,
  involucrado,
  archivos,
  incidencia,
  comun,
  instancia,
  telefonos,
  estudiantes,
  usuarios,
  rol_permiso,
  permiso,
  roles,
  categorias,
  grupos,
  carreras,
  itr,
  auditoria,
  tokens_revocados
RESTART IDENTITY CASCADE;

-- ----------------------------------------------------------------------
-- 2) BASELINE: usuarios de seed original (db/03_seed_data.sql).
--    Quedan con id_usuario = 1 y 2 (orden fijo -> IDs deterministas).
--    id_estudiante = 1 (Juan Pérez) se usa más abajo como estudiante
--    "ajeno" para el contraste ADMIN vs 403 de ESTUDIANTE.
-- ----------------------------------------------------------------------
-- Los roles se crean antes: usuarios.id_rol es obligatorio desde AUTH-05.
INSERT INTO roles (nombre, activo) VALUES
  ('ADMIN', true), ('FUNCIONARIO', true), ('ESTUDIANTE', true), ('INVITADO', true);

INSERT INTO usuarios (cedula, nombre, apellido, email, password, id_rol)
SELECT v.cedula, v.nombre, v.apellido, v.email, 'changeit', r.id_rol
FROM (VALUES
  ('1.234.567-8', 'Juan',  'Pérez', 'juan.perez@example.com'),
  ('4.567.890-1', 'María', 'Gómez', 'maria.gomez@example.com')
) AS v(cedula, nombre, apellido, email)
CROSS JOIN roles r WHERE r.nombre = 'ESTUDIANTE';

INSERT INTO estudiantes (id_estudiante, fecha_nacimiento)
SELECT id_usuario, '2000-05-15'::date FROM usuarios WHERE cedula = '1.234.567-8'
UNION ALL
SELECT id_usuario, '2002-11-23'::date FROM usuarios WHERE cedula = '4.567.890-1';

-- ----------------------------------------------------------------------
-- 3) BASELINE: roles
-- ----------------------------------------------------------------------
-- Creados antes de insertar usuarios para cumplir su rol obligatorio.

-- ----------------------------------------------------------------------
-- 4) BASELINE: permisos (UNIQUE en nombre + catálogo + mapeo rol<->permiso)
-- ----------------------------------------------------------------------
DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint
                 WHERE conname = 'uq_permiso_nombre'
                   AND conrelid = 'proyecto.permiso'::regclass) THEN
    ALTER TABLE permiso ADD CONSTRAINT uq_permiso_nombre UNIQUE (nombre);
  END IF;
END $$;

INSERT INTO permiso (nombre, categoria) VALUES
  ('ESTUDIANTE_LEER','ESTUDIANTE'), ('ESTUDIANTE_CREAR','ESTUDIANTE'),
  ('ESTUDIANTE_EDITAR','ESTUDIANTE'), ('ESTUDIANTE_ELIMINAR','ESTUDIANTE'),
  ('INSTANCIA_LEER','INSTANCIA'), ('INSTANCIA_CREAR','INSTANCIA'),
  ('INSTANCIA_EDITAR','INSTANCIA'), ('INSTANCIA_ELIMINAR','INSTANCIA'),
  ('RECORDATORIO_GESTION','RECORDATORIO'), ('CATALOGO_GESTION','CATALOGO'),
  ('REPORTE_VER','REPORTE');

INSERT INTO rol_permiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso
FROM roles r CROSS JOIN permiso p
WHERE r.nombre IN ('ADMIN','FUNCIONARIO');

INSERT INTO rol_permiso (id_rol, id_permiso)
SELECT r.id_rol, p.id_permiso
FROM roles r JOIN permiso p ON p.nombre LIKE '%\_LEER'
WHERE r.nombre = 'ESTUDIANTE';

-- ----------------------------------------------------------------------
-- 4b) BASELINE: catálogo de tipos de recordatorio (semilla de db/08).
--     Se vacía y re-siembra porque la demo da de alta un tipo nuevo
--     ('TALLER'): sin esto, la segunda toma choca contra el UNIQUE de
--     'nombre' y el POST devuelve 400, rompiendo los requests que
--     encadenan su id.
-- ----------------------------------------------------------------------
INSERT INTO tipos_recordatorio (nombre) VALUES
  ('SEGUIMIENTO'), ('ENTREVISTA'), ('ADMINISTRATIVO'), ('ACADEMICO'), ('OTRO');

-- ----------------------------------------------------------------------
-- 5) BASELINE: los 3 actores de demo (password 'Cambiar123' -> hash BCrypt).
--    Quedan con id_usuario = 3 (admin), 4 (funcionario), 5 (estudiante),
--    en el orden en que se insertan más abajo.
-- ----------------------------------------------------------------------
-- El rol vive en usuarios.id_rol. Solo el estudiante lleva ficha en 'estudiantes':
-- admin y funcionario NO son estudiantes y por eso no salen en GET /api/estudiante/v1.

-- ADMIN
INSERT INTO usuarios (cedula, nombre, apellido, email, password, activo, id_rol)
SELECT '5.000.002-2','Ana','Admin','admin@example.com',
       '$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', true, r.id_rol
FROM roles r WHERE r.nombre='ADMIN';

-- FUNCIONARIO
INSERT INTO usuarios (cedula, nombre, apellido, email, password, activo, id_rol)
SELECT '5.000.001-1','Fede','Funcionario','funcionario@example.com',
       '$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', true, r.id_rol
FROM roles r WHERE r.nombre='FUNCIONARIO';

-- ESTUDIANTE = usuario con rol + ficha en estudiantes
INSERT INTO usuarios (cedula, nombre, apellido, email, password, activo, id_rol)
SELECT '5.000.003-3','Esteban','Estudiante','estudiante@example.com',
       '$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', true, r.id_rol
FROM roles r WHERE r.nombre='ESTUDIANTE';
INSERT INTO estudiantes (id_estudiante, fecha_nacimiento)
SELECT u.id_usuario, '2003-06-15'::date
FROM usuarios u WHERE u.email='estudiante@example.com';

-- ----------------------------------------------------------------------
-- 6) Datos sensibles deterministas (para mostrar la redacción por rol)
-- ----------------------------------------------------------------------
-- Estudiante de demo (su propia ficha): datos completos
UPDATE estudiantes e SET
  sede='Durazno', departamento='Durazno', direccion='Calle 33 #1234',
  sistema_salud='ASSE', motivo_derivacion='Dificultades academicas',
  observaciones='Asiste regularmente',
  observaciones_conf='CONFIDENCIAL: seguimiento psicologico'
FROM usuarios u
WHERE u.id_usuario = e.id_estudiante AND u.email = 'estudiante@example.com';

-- Estudiante "ajeno" id 1 = Juan Pérez (vista del ADMIN y 403 del estudiante)
UPDATE estudiantes SET
  direccion          = 'Av. Italia 4500',
  sistema_salud       = 'Medica Uruguaya',
  motivo_derivacion   = 'Derivacion por inasistencias',
  observaciones       = 'En seguimiento academico',
  observaciones_conf  = 'CONFIDENCIAL: situacion familiar compleja'
WHERE id_estudiante = 1;

COMMIT;

-- ----------------------------------------------------------------------
-- 7) Verificación (se imprime al correr): todo lo que no es baseline
--    debe quedar en 0.
-- ----------------------------------------------------------------------
SELECT 'usuarios' AS que, count(*) AS n FROM usuarios
UNION ALL SELECT 'estudiantes', count(*) FROM estudiantes
UNION ALL SELECT 'roles', count(*) FROM roles
UNION ALL SELECT 'permisos', count(*) FROM permiso
UNION ALL SELECT 'rol_permiso', count(*) FROM rol_permiso
UNION ALL SELECT 'tipos_recordatorio (debe ser 5)', count(*) FROM tipos_recordatorio
UNION ALL SELECT 'carreras (debe ser 0)', count(*) FROM carreras
UNION ALL SELECT 'grupos (debe ser 0)', count(*) FROM grupos
UNION ALL SELECT 'categorias (debe ser 0)', count(*) FROM categorias
UNION ALL SELECT 'telefonos (debe ser 0)', count(*) FROM telefonos
UNION ALL SELECT 'archivos (debe ser 0)', count(*) FROM archivos
UNION ALL SELECT 'itr (debe ser 0)', count(*) FROM itr
UNION ALL SELECT 'instancias (debe ser 0)', count(*) FROM instancia
UNION ALL SELECT 'recordatorios (debe ser 0)', count(*) FROM recordatorios
UNION ALL SELECT 'involucrados (debe ser 0)', count(*) FROM involucrado
UNION ALL SELECT 'auditoria (debe ser 0)', count(*) FROM auditoria;

SELECT u.email,
       COALESCE(r.nombre, 'ESTUDIANTE') AS rol,
       (e.id_estudiante IS NOT NULL) AS es_estudiante,
       u.id_usuario AS id
FROM usuarios u
LEFT JOIN roles r ON r.id_rol = u.id_rol
LEFT JOIN estudiantes e ON e.id_estudiante = u.id_usuario
ORDER BY u.id_usuario;
