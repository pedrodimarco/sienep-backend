SET SEARCH_PATH TO proyecto;

-- =====================================================
-- Seed de DEMO para el video (idempotente)
-- Actores con password conocida = 'Cambiar123' (hash BCrypt) para mostrar
-- el control de acceso por rol y la redacción de datos sensibles.
-- =====================================================
-- Hash BCrypt de 'Cambiar123':
--   $2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2

-- El rol vive en usuarios.id_rol. Admin y funcionario NO son estudiantes.

-- ADMIN (ya creado antes; lo dejamos idempotente por las dudas)
INSERT INTO usuarios (cedula, nombre, apellido, email, password, activo, id_rol)
SELECT '5.000.002-2','Ana','Admin','admin@example.com',
   '$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', true, r.id_rol
FROM roles r WHERE r.nombre = 'ADMIN'
ON CONFLICT (email) DO NOTHING;

-- FUNCIONARIO (usuario base existente). Fijamos password conocida.
UPDATE usuarios
SET password='$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', activo=true
WHERE email='funcionario@example.com';

-- ESTUDIANTE de prueba (usuario + ficha con DATOS SENSIBLES cargados, para demostrar
-- la redacción cuando lo consulta un no privilegiado).
INSERT INTO usuarios (cedula, nombre, apellido, email, password, activo, id_rol)
SELECT '5.000.003-3','Esteban','Estudiante','estudiante@example.com',
   '$2b$10$vhJ3MD5DReAzs9/QZXUH/OzelrGJ4sTVchyv6SQP.UqDf2m5BGxZ2', true, r.id_rol
FROM roles r WHERE r.nombre = 'ESTUDIANTE'
ON CONFLICT (email) DO NOTHING;

UPDATE usuarios u
SET id_rol = r.id_rol
FROM roles r
WHERE (u.email = 'admin@example.com'       AND r.nombre = 'ADMIN')
   OR (u.email = 'funcionario@example.com' AND r.nombre = 'FUNCIONARIO')
   OR (u.email = 'estudiante@example.com'  AND r.nombre = 'ESTUDIANTE');

INSERT INTO estudiantes (id_estudiante, fecha_nacimiento, sede, departamento, direccion,
                         sistema_salud, motivo_derivacion, observaciones, observaciones_conf)
SELECT u.id_usuario, '2003-06-15'::date, 'Durazno', 'Durazno', 'Calle 33 #1234',
       'ASSE', 'Dificultades academicas', 'Asiste regularmente',
       'CONFIDENCIAL: seguimiento psicologico'
FROM usuarios u
WHERE u.email='estudiante@example.com'
ON CONFLICT (id_estudiante) DO NOTHING;

-- Estudiante "ajeno" (id 1) con datos sensibles, para el contraste en la vista del ADMIN
-- y para que la consulta de un ESTUDIANTE a este id devuelva 403.
UPDATE estudiantes SET
  direccion          = COALESCE(direccion,          'Av. Italia 4500'),
  sistema_salud      = COALESCE(sistema_salud,      'Medica Uruguaya'),
  motivo_derivacion  = COALESCE(motivo_derivacion,  'Derivacion por inasistencias'),
  observaciones      = COALESCE(observaciones,      'En seguimiento academico'),
  observaciones_conf = COALESCE(observaciones_conf, 'CONFIDENCIAL: situacion familiar compleja')
WHERE id_estudiante = 1;
