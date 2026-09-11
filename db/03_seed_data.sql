SET SEARCH_PATH TO proyecto;

INSERT INTO usuarios
    (cedula, nombre, apellido, email, password)
VALUES
    ('1.234.567-8', 'Juan',  'Pérez', 'juan.perez@example.com',  'changeit'),
    ('4.567.890-1', 'María', 'Gómez', 'maria.gomez@example.com', 'changeit');

INSERT INTO estudiantes
    (id_estudiante, fecha_nacimiento)
SELECT id_usuario, '2000-05-15'::date FROM usuarios WHERE cedula = '1.234.567-8'
UNION ALL
SELECT id_usuario, '2002-11-23'::date FROM usuarios WHERE cedula = '4.567.890-1';
