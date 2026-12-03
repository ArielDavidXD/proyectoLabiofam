-- Permite registrar una nueva alerta de agua cuando el acumulado vuelve a cruzar
-- la meta acumulada en otro mes del mismo año.
BEGIN;

DROP INDEX IF EXISTS uq_notificacion_agua_anual;
CREATE UNIQUE INDEX IF NOT EXISTS uq_notificacion_agua_periodo
  ON notificacion(tipo, elemento, anio, mes)
  WHERE tipo='EXCESO_AGUA';

COMMIT;
