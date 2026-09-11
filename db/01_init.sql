-- 1) Solo en el caso de que no exista el usuario, porque lo crea Docker

--CREATE ROLE sienep_user LOGIN PASSWORD 'admin';

SELECT 'CREATE DATABASE sienep OWNER sienep_user'
    WHERE NOT EXISTS (
    SELECT 1
    FROM pg_database
    WHERE datname = 'sienep'
)\gexec

\connect sienep

CREATE SCHEMA IF NOT EXISTS proyecto AUTHORIZATION sienep_user;

GRANT ALL PRIVILEGES ON DATABASE sienep TO sienep_user;
GRANT ALL ON SCHEMA proyecto TO sienep_user;

ALTER DEFAULT PRIVILEGES IN SCHEMA proyecto
GRANT ALL ON TABLES TO sienep_user;

ALTER DEFAULT PRIVILEGES IN SCHEMA proyecto
GRANT ALL ON SEQUENCES TO sienep_user;

ALTER ROLE sienep_user SET search_path TO proyecto;