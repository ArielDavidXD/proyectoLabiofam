-- Normaliza el nombre del tipo productivo de CRE a CREE.
BEGIN;

ALTER TABLE centro DROP CONSTRAINT IF EXISTS ck_centro_tipo_unidad_productiva;
ALTER TABLE centro DROP CONSTRAINT IF EXISTS centro_tipo_unidad_productiva_check;
ALTER TABLE meta_agua DROP CONSTRAINT IF EXISTS meta_agua_tipo_unidad_productiva_check;

UPDATE centro SET tipo_unidad_productiva='CREE' WHERE tipo_unidad_productiva='CRE';
UPDATE meta_agua SET tipo_unidad_productiva='CREE' WHERE tipo_unidad_productiva='CRE';

ALTER TABLE centro ADD CONSTRAINT ck_centro_tipo_unidad_productiva
  CHECK (tipo_unidad_productiva IN ('CREE','UCTB','LABIOFAM'));
ALTER TABLE meta_agua ADD CONSTRAINT meta_agua_tipo_unidad_productiva_check
  CHECK (tipo_unidad_productiva IN ('CREE','UCTB','LABIOFAM'));

COMMIT;
