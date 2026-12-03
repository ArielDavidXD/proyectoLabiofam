-- ============================================================
-- DATOS DE PRUEBA — Sistema LABIOFAM
-- Ejecutar SOLO si la base de datos está vacía (excepto admin)
-- Ejecutar como: psql -U labiofam -d labiofam -p 5433 -f seed.sql
-- ============================================================

-- 1. Productos
INSERT INTO producto (nombre, unidad, precio, origen)
VALUES
  ('Trichoderma harzianum', 't', 1250.00, 'Planta Central'),
  ('Bacillus thuringiensis', 'kg', 85.00, 'Planta Central'),
  ('Beauveria bassiana', 'kg', 92.50, 'Planta Central')
ON CONFLICT (nombre) DO NOTHING;

-- 2. Centros
INSERT INTO centro (nombre, tipo_unidad_productiva)
VALUES ('CREE Sandino', 'CREE')
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO centro (nombre, tipo_unidad_productiva)
VALUES ('CREE Los Palacios', 'CREE')
ON CONFLICT (nombre) DO NOTHING;

-- 3. Asignar productos a centros
INSERT INTO centro_producto (centro_id, producto_id)
SELECT c.id, p.id FROM centro c, producto p
WHERE c.nombre='CREE Sandino' AND p.nombre IN ('Trichoderma harzianum','Bacillus thuringiensis')
ON CONFLICT DO NOTHING;

INSERT INTO centro_producto (centro_id, producto_id)
SELECT c.id, p.id FROM centro c, producto p
WHERE c.nombre='CREE Los Palacios' AND p.nombre IN ('Trichoderma harzianum','Beauveria bassiana')
ON CONFLICT DO NOTHING;

-- 4. Usuarios de prueba
-- NOTA: Estos usuarios se crean con hash ficticio.
-- Después de ejecutar este script, restablezca las contraseñas
-- desde la cuenta admin en la aplicación (CU-10).
-- O mejor, cree los usuarios desde la interfaz del administrador.

-- 5. Metas de producción 2026
INSERT INTO meta_produccion (producto_id, anio, meta_cantidad, destino)
SELECT p.id, 2026, 120.0, 'Cultivos Varios'
FROM producto p WHERE p.nombre='Trichoderma harzianum'
ON CONFLICT (producto_id, anio) DO NOTHING;

INSERT INTO meta_produccion (producto_id, anio, meta_cantidad, destino)
SELECT p.id, 2026, 800.0, 'Sanidad Vegetal'
FROM producto p WHERE p.nombre='Bacillus thuringiensis'
ON CONFLICT (producto_id, anio) DO NOTHING;

INSERT INTO meta_produccion (producto_id, anio, meta_cantidad, destino)
SELECT p.id, 2026, 500.0, 'Sanidad Vegetal'
FROM producto p WHERE p.nombre='Beauveria bassiana'
ON CONFLICT (producto_id, anio) DO NOTHING;

-- Metas complementarias moderadas para el resto del catálogo de productos.
INSERT INTO meta_produccion (producto_id, anio, meta_cantidad, destino)
SELECT p.id, 2026, v.meta, v.destino
FROM (VALUES
  ('Nicosave', 5.0::numeric, 'Sanidad Vegetal'),
  ('Metarhizium', 15.0::numeric, 'Sanidad Vegetal'),
  ('Rhyzobium', 500.0::numeric, 'Cultivos Varios'),
  ('Fosforina', 800.0::numeric, 'Cultivos Varios'),
  ('Azotofos', 1000.0::numeric, 'Cultivos Varios')
) AS v(nombre, meta, destino)
JOIN producto p ON p.nombre=v.nombre
ON CONFLICT (producto_id, anio) DO NOTHING;

-- 6. Meta anual de agua del tipo CREE
INSERT INTO meta_agua (tipo_unidad_productiva, anio, meta_anual)
VALUES ('CREE', 2026, 15000.0)
ON CONFLICT (tipo_unidad_productiva, anio) DO NOTHING;

SELECT 'Datos de prueba insertados correctamente.' AS resultado;
