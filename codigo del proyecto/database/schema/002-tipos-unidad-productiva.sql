-- Migra el antiguo grupo de agua al tipo fijo de unidad productiva.
-- Conserva los catálogos y metas anteriores como respaldo para una reversión manual.
BEGIN;

ALTER TABLE centro ADD COLUMN tipo_unidad_productiva VARCHAR(32);

DO $$
BEGIN
  IF EXISTS (
    SELECT 1
    FROM centro c JOIN grupo_agua g ON g.id = c.grupo_agua_id
    WHERE CASE
      WHEN upper(g.nombre) LIKE '%UCTB%' THEN 'UCTB'
      WHEN upper(g.nombre) LIKE '%LABIOFAM%' OR upper(g.nombre) LIKE '%BIOFAN%' OR upper(g.nombre) LIKE '%PLANTA%' THEN 'LABIOFAM'
      WHEN upper(g.nombre) LIKE '%CRE%' THEN 'CREE'
      ELSE NULL
    END IS NULL
  ) THEN
    RAISE EXCEPTION 'Hay centros asociados a grupos que no se pueden convertir automáticamente. Revise grupo_agua antes de migrar.';
  END IF;
END $$;

UPDATE centro c
SET tipo_unidad_productiva = CASE
  WHEN upper(g.nombre) LIKE '%UCTB%' THEN 'UCTB'
  WHEN upper(g.nombre) LIKE '%LABIOFAM%' OR upper(g.nombre) LIKE '%BIOFAN%' OR upper(g.nombre) LIKE '%PLANTA%' THEN 'LABIOFAM'
  WHEN upper(g.nombre) LIKE '%CRE%' THEN 'CREE'
END
FROM grupo_agua g
WHERE g.id = c.grupo_agua_id;

ALTER TABLE centro ALTER COLUMN tipo_unidad_productiva SET NOT NULL;
ALTER TABLE centro ADD CONSTRAINT ck_centro_tipo_unidad_productiva
  CHECK (tipo_unidad_productiva IN ('CREE','UCTB','LABIOFAM'));
-- Mantener el dato anterior para poder inspeccionarlo, pero dejar que las altas nuevas
-- usen exclusivamente el tipo fijo nuevo.
ALTER TABLE centro ALTER COLUMN grupo_agua_id DROP NOT NULL;

ALTER TABLE meta_agua RENAME TO meta_agua_grupo_legacy;

DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM meta_agua_grupo_legacy m JOIN grupo_agua g ON g.id = m.grupo_agua_id
    WHERE CASE
      WHEN upper(g.nombre) LIKE '%UCTB%' THEN 'UCTB'
      WHEN upper(g.nombre) LIKE '%LABIOFAM%' OR upper(g.nombre) LIKE '%BIOFAN%' OR upper(g.nombre) LIKE '%PLANTA%' THEN 'LABIOFAM'
      WHEN upper(g.nombre) LIKE '%CRE%' THEN 'CREE'
      ELSE NULL
    END IS NULL
  ) THEN
    RAISE EXCEPTION 'Hay metas asociadas a grupos que no se pueden convertir automáticamente. Revise grupo_agua antes de migrar.';
  END IF;
END $$;

CREATE TABLE meta_agua (
  id BIGSERIAL PRIMARY KEY,
  tipo_unidad_productiva VARCHAR(32) NOT NULL
    CHECK (tipo_unidad_productiva IN ('CREE','UCTB','LABIOFAM')),
  anio INT NOT NULL,
  meta_anual NUMERIC(14,2) NOT NULL CHECK(meta_anual >= 0),
  UNIQUE(tipo_unidad_productiva, anio)
);

-- Si varias agrupaciones antiguas representan el mismo tipo, sumar sus metas.
INSERT INTO meta_agua(tipo_unidad_productiva, anio, meta_anual)
SELECT CASE
    WHEN upper(g.nombre) LIKE '%UCTB%' THEN 'UCTB'
    WHEN upper(g.nombre) LIKE '%LABIOFAM%' OR upper(g.nombre) LIKE '%BIOFAN%' OR upper(g.nombre) LIKE '%PLANTA%' THEN 'LABIOFAM'
    WHEN upper(g.nombre) LIKE '%CRE%' THEN 'CREE'
  END,
  m.anio,
  sum(m.meta_anual)
FROM meta_agua_grupo_legacy m
JOIN grupo_agua g ON g.id = m.grupo_agua_id
GROUP BY 1, m.anio;

COMMIT;
