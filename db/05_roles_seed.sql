SET SEARCH_PATH TO proyecto;

-- =====================================================
-- Roles preexistentes
-- =====================================================
INSERT INTO roles (nombre, activo)
VALUES ('ADMIN', true),
       ('FUNCIONARIO', true),
       ('ESTUDIANTE', true),
       ('INVITADO', true)
ON CONFLICT (nombre) DO NOTHING;

-- =====================================================
-- Usuarios de prueba (uno por rol). Password BCrypt = 'Cambiar123' para los tres.
-- El rol vive en usuarios.id_rol: solo el estudiante lleva además ficha en
-- 'estudiantes'. Admin y funcionario NO son estudiantes.
-- =====================================================
INSERT INTO usuarios (cedula, nombre, apellido, email, password, activo, id_rol)
SELECT v.cedula, v.nombre, v.apellido, v.email,
       '$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', true, r.id_rol
FROM (VALUES
       ('5.000.001-1', 'Fede', 'Funcionario', 'funcionario@example.com', 'FUNCIONARIO'),
       ('5.000.002-2', 'Ana', 'Admin', 'admin@example.com', 'ADMIN'),
       ('5.000.003-3', 'Esteban', 'Estudiante', 'estudiante@example.com', 'ESTUDIANTE')
) AS v(cedula, nombre, apellido, email, rol)
JOIN roles r ON r.nombre = v.rol
ON CONFLICT (email) DO NOTHING;

UPDATE usuarios u
SET id_rol = r.id_rol
FROM roles r
WHERE (u.email = 'funcionario@example.com' AND r.nombre = 'FUNCIONARIO')
   OR (u.email = 'admin@example.com'       AND r.nombre = 'ADMIN')
   OR (u.email = 'estudiante@example.com'  AND r.nombre = 'ESTUDIANTE');

-- Solo el estudiante lleva ficha
INSERT INTO estudiantes (id_estudiante, fecha_nacimiento)
SELECT u.id_usuario, '2003-06-15'::date
FROM usuarios u
WHERE u.email = 'estudiante@example.com'
ON CONFLICT (id_estudiante) DO NOTHING;

INSERT INTO permiso (nombre, categoria)
VALUES ('ESTUDIANTE_LEER', 'ESTUDIANTE'),
       ('ESTUDIANTE_CREAR', 'ESTUDIANTE'),
       ('ESTUDIANTE_EDITAR', 'ESTUDIANTE'),
       ('ESTUDIANTE_ELIMINAR', 'ESTUDIANTE'),
       ('INSTANCIA_LEER', 'INSTANCIA'),
       ('INSTANCIA_CREAR', 'INSTANCIA'),
       ('INSTANCIA_EDITAR', 'INSTANCIA'),
       ('INSTANCIA_ELIMINAR', 'INSTANCIA'),
       ('RECORDATORIO_GESTION', 'RECORDATORIO'),
       ('CATALOGO_GESTION', 'CATALOGO'),
       ('REPORTE_VER', 'REPORTE')
ON CONFLICT DO NOTHING;
