SET SEARCH_PATH TO proyecto;

INSERT INTO usuarios
    (cedula, nombre, apellido, email, password)
VALUES
    ('12345678', 'Juan',  'Pérez', 'juan.perez@example.com',  'changeit'),
    ('45678901', 'María', 'Gómez', 'maria.gomez@example.com', 'changeit');

INSERT INTO estudiantes
    (id_estudiante, fecha_nacimiento)
SELECT id_usuario, '2000-05-15'::date FROM usuarios WHERE cedula = '12345678'
UNION ALL
SELECT id_usuario, '2002-11-23'::date FROM usuarios WHERE cedula = '45678901';
