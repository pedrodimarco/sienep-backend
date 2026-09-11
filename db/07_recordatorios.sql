SET SEARCH_PATH TO proyecto;

-- =====================================================
-- Recordatorios: recurrencia y tipo
-- =====================================================
ALTER TABLE recordatorios ADD COLUMN IF NOT EXISTS frecuencia VARCHAR(20);
ALTER TABLE recordatorios ADD COLUMN IF NOT EXISTS fecha_fin  TIMESTAMP;
ALTER TABLE recordatorios ADD COLUMN IF NOT EXISTS tipo       VARCHAR(30);

-- Recordatorios existentes pasan a no recurrentes
UPDATE recordatorios SET frecuencia = 'NINGUNA' WHERE frecuencia IS NULL;
