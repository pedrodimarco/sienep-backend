SET SEARCH_PATH TO proyecto;

-- =====================================================
-- Catálogos
-- =====================================================


DO $$
    DECLARE r record;
    BEGIN
        FOR r IN SELECT tablename FROM pg_tables WHERE schemaname='proyecto' AND tableowner <> 'sienep_user' LOOP
                EXECUTE format('ALTER TABLE proyecto.%I OWNER TO sienep_user', r.tablename);
            END LOOP;
        FOR r IN SELECT sequencename FROM pg_sequences WHERE schemaname='proyecto' AND sequenceowner <> 'sienep_user' LOOP
                EXECUTE format('ALTER SEQUENCE proyecto.%I OWNER TO sienep_user', r.sequencename);
            END LOOP;
    END $$;


CREATE TABLE if not exists roles (
    id_rol             BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(50)  NOT NULL UNIQUE,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP
);

CREATE TABLE if not exists  carreras (
    id_carrera         BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(50)  NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP
);

CREATE TABLE  if not exists  categorias (
    id_categoria       BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(50)  NOT NULL,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP
);

CREATE TABLE if not exists  grupos (
    id_grupo           BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(50)  NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    id_carrera         BIGINT       NOT NULL,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP,
    CONSTRAINT fk_grupo_carrera FOREIGN KEY (id_carrera) REFERENCES carreras (id_carrera)
);

-- =====================================================
-- Usuarios (jerarquía JOINED: usuarios -> estudiantes)
-- =====================================================

CREATE TABLE if not exists  usuarios (
    id_usuario         BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(50)  NOT NULL,
    apellido           VARCHAR(50)  NOT NULL,
    email              VARCHAR(150) NOT NULL UNIQUE,
    cedula             VARCHAR(20)  NOT NULL UNIQUE,
    password           VARCHAR(100) NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    id_rol             BIGINT,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES roles (id_rol)
);

-- Tabla hija de usuarios (JOINED): id_estudiante = PK y FK a usuarios.id_usuario
CREATE TABLE if not exists  estudiantes (
    id_estudiante      BIGINT PRIMARY KEY,
    fecha_nacimiento   DATE         NOT NULL,
    sede               VARCHAR(50),
    departamento       VARCHAR(50),
    direccion          VARCHAR(100),
    sistema_salud      VARCHAR(50),
    motivo_derivacion  VARCHAR(200),
    observaciones      VARCHAR(200),
    observaciones_conf VARCHAR(200),
    id_carrera         BIGINT,
    id_grupo           BIGINT,
    CONSTRAINT fk_estudiante_usuario FOREIGN KEY (id_estudiante) REFERENCES usuarios (id_usuario),
    CONSTRAINT fk_estudiante_carrera FOREIGN KEY (id_carrera)    REFERENCES carreras (id_carrera),
    CONSTRAINT fk_estudiante_grupo   FOREIGN KEY (id_grupo)      REFERENCES grupos   (id_grupo)
);

CREATE TABLE if not exists  telefonos (
    id_telefono        BIGSERIAL PRIMARY KEY,
    numero             VARCHAR(30)  NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    id_estudiante      BIGINT       NOT NULL,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP,
    CONSTRAINT fk_telefono_estudiante FOREIGN KEY (id_estudiante) REFERENCES estudiantes (id_estudiante)
);

-- =====================================================
-- Instancia (jerarquía JOINED: instancia -> incidencia / comun)
-- =====================================================

CREATE TABLE if not exists instancia (
    id_instancia          BIGSERIAL PRIMARY KEY,
    cod_instancia         BIGINT       NOT NULL UNIQUE,
    titulo                VARCHAR(255) NOT NULL,
    descripcion           TEXT         NOT NULL,
    activa                BOOLEAN      NOT NULL,
    fec_hora              TIMESTAMP    NOT NULL,
    com_confidencial      TEXT         NOT NULL,
    id_estudiante         BIGINT       NOT NULL,
    fecha_creacion        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion    TIMESTAMP,
    CONSTRAINT fk_instancia_estudiante FOREIGN KEY (id_estudiante) REFERENCES estudiantes (id_estudiante)
);

CREATE TABLE if not exists incidencia (
    id_instancia_incidencia BIGINT PRIMARY KEY,
    lugar                   VARCHAR(255) NOT NULL,
    CONSTRAINT fk_incidencia_instancia FOREIGN KEY (id_instancia_incidencia) REFERENCES instancia (id_instancia)
);

CREATE TABLE if not exists  comun (
    id_instancia_comun BIGINT PRIMARY KEY,
    id_categoria       BIGINT NOT NULL,
    CONSTRAINT fk_comun_instancia FOREIGN KEY (id_instancia_comun) REFERENCES instancia  (id_instancia),
    CONSTRAINT fk_comun_categoria FOREIGN KEY (id_categoria)       REFERENCES categorias (id_categoria)
);

-- =====================================================
-- Recordatorios
-- =====================================================

CREATE TABLE if not exists recordatorios (
    id_recordatorio    BIGSERIAL PRIMARY KEY,
    cod_recordatorio   BIGINT       NOT NULL UNIQUE,
    titulo             VARCHAR(150) NOT NULL,
    fecha_hora         TIMESTAMP    NOT NULL,
    activo             BOOLEAN      NOT NULL DEFAULT TRUE,
    id_instancia       BIGINT       NOT NULL,
    fecha_creacion     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP,
    CONSTRAINT fk_recordatorio_instancia FOREIGN KEY (id_instancia) REFERENCES instancia (id_instancia)
);

-- =====================================================
-- ITR / Permisos / Archivos / Involucrados
-- (tablas de las entidades agregadas al modelo, necesarias para ddl-auto: validate)
-- =====================================================

CREATE TABLE if not exists itr (
    id_itr             BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(30)  NOT NULL
);

CREATE TABLE if not exists  permiso (
    id_permiso         BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(30)  NOT NULL,
    categoria          VARCHAR(30)  NOT NULL
);

-- Join M:N Rol <-> Permiso (@ManyToMany / @JoinTable name="rol_permiso")
CREATE TABLE if not exists rol_permiso (
    id_rol             BIGINT NOT NULL,
    id_permiso         BIGINT NOT NULL,
    PRIMARY KEY (id_rol, id_permiso),
    CONSTRAINT fk_rolpermiso_rol     FOREIGN KEY (id_rol)     REFERENCES roles   (id_rol),
    CONSTRAINT fk_rolpermiso_permiso FOREIGN KEY (id_permiso) REFERENCES permiso (id_permiso)
);

CREATE TABLE if not exists  archivos (
    id_archivo         BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(30)  NOT NULL,
    formato            VARCHAR(255) NOT NULL,
    url_archivo        VARCHAR(255) NOT NULL,
    tamanio            VARCHAR(255) NOT NULL,
    url_vis_previa     VARCHAR(255),
    id_estudiante      BIGINT,
    CONSTRAINT fk_archivo_estudiante FOREIGN KEY (id_estudiante) REFERENCES estudiantes (id_estudiante)
);

CREATE TABLE if not exists  involucrado (
    id_involucrado     BIGSERIAL PRIMARY KEY,
    nombre             VARCHAR(30) NOT NULL,
    id_incidencia      BIGINT,
    CONSTRAINT fk_involucrado_incidencia FOREIGN KEY (id_incidencia) REFERENCES incidencia (id_instancia_incidencia)
);

-- Carrera @ManyToOne Itr -> FK id_itr (se agrega acá porque la tabla 'itr' se crea recién ahora)
ALTER TABLE carreras ADD COLUMN if not exists  id_itr BIGINT;
ALTER TABLE carreras ADD CONSTRAINT  fk_carrera_itr FOREIGN KEY (id_itr) REFERENCES itr (id_itr);
ALTER TABLE recordatorios ADD COLUMN if not exists  fecha_fin timestamp;

