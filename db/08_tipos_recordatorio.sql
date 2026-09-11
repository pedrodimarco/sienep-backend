SET SEARCH_PATH TO proyecto;

-- =====================================================
-- Tipos de recordatorio configurables (RF38-RF40)
-- Reemplaza el enum fijo TipoRecordatorio por un catálogo editable.
-- Re-ejecutable: seguro sobre una base ya migrada.
-- =====================================================
CREATE TABLE IF NOT EXISTS tipos_recordatorio (
    id_tipo_recordatorio BIGSERIAL PRIMARY KEY,
    nombre               VARCHAR(30) NOT NULL UNIQUE,
    fecha_creacion       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion   TIMESTAMP
);

-- Semilla con los valores que antes eran el enum
INSERT INTO tipos_recordatorio (nombre) VALUES
    ('SEGUIMIENTO'),
    ('ENTREVISTA'),
    ('ADMINISTRATIVO'),
    ('ACADEMICO'),
    ('OTRO')
ON CONFLICT (nombre) DO NOTHING;

ALTER TABLE recordatorios ADD COLUMN IF NOT EXISTS id_tipo_recordatorio BIGINT;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_recordatorio_tipo') THEN
        ALTER TABLE recordatorios
            ADD CONSTRAINT fk_recordatorio_tipo
            FOREIGN KEY (id_tipo_recordatorio) REFERENCES tipos_recordatorio (id_tipo_recordatorio);
    END IF;
END $$;

-- Migra el valor del viejo enum (columna 'tipo') al catálogo y elimina la columna
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = 'proyecto'
                 AND table_name = 'recordatorios'
                 AND column_name = 'tipo') THEN
        UPDATE recordatorios r
           SET id_tipo_recordatorio = t.id_tipo_recordatorio
          FROM tipos_recordatorio t
         WHERE r.tipo = t.nombre
           AND r.id_tipo_recordatorio IS NULL;

        ALTER TABLE recordatorios DROP COLUMN tipo;
    END IF;
END $$;
