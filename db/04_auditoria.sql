SET SEARCH_PATH TO proyecto;

CREATE TABLE if not exists auditoria (
    id_auditoria   BIGSERIAL    PRIMARY KEY,
    usuario_email  VARCHAR(150) NOT NULL,
    operacion      VARCHAR(20)  NOT NULL,
    entidad        VARCHAR(50),
    id_entidad     BIGINT,
    detalle        TEXT,
    direccion_ip   VARCHAR(50),
    fecha_hora     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    exitoso        BOOLEAN      NOT NULL
);
