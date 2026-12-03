CREATE TABLE IF NOT EXISTS usuario (
  id BIGSERIAL PRIMARY KEY,
  nombre_completo VARCHAR(60) NOT NULL CHECK (length(nombre_completo) BETWEEN 3 AND 60),
  usuario VARCHAR(30) NOT NULL UNIQUE CHECK (usuario ~ '^[a-z0-9._]{3,30}$'),
  contrasena_hash TEXT NOT NULL,
  rol VARCHAR(32) NOT NULL CHECK (rol IN ('RESPONSABLE_CENTRO','ESPECIALISTA_PRODUCCION','DIRECTIVO','ADMINISTRADOR')),
  centro_id BIGINT,
  activo BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS centro (id BIGSERIAL PRIMARY KEY, nombre VARCHAR(100) NOT NULL UNIQUE, tipo_unidad_productiva VARCHAR(32) NOT NULL CHECK(tipo_unidad_productiva IN ('CREE','UCTB','LABIOFAM')), activo BOOLEAN NOT NULL DEFAULT TRUE);
CREATE TABLE IF NOT EXISTS producto (id BIGSERIAL PRIMARY KEY, nombre VARCHAR(60) NOT NULL UNIQUE, unidad VARCHAR(30) NOT NULL, precio NUMERIC(10,4) NOT NULL CHECK(precio>0), origen VARCHAR(100) NOT NULL, activo BOOLEAN NOT NULL DEFAULT TRUE);
CREATE TABLE IF NOT EXISTS centro_producto (centro_id BIGINT NOT NULL REFERENCES centro(id), producto_id BIGINT NOT NULL REFERENCES producto(id), PRIMARY KEY(centro_id, producto_id));
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='fk_usuario_centro') THEN
    ALTER TABLE usuario ADD CONSTRAINT fk_usuario_centro FOREIGN KEY (centro_id) REFERENCES centro(id);
  END IF;
END $$;
CREATE TABLE IF NOT EXISTS parte (id BIGSERIAL PRIMARY KEY, centro_id BIGINT NOT NULL REFERENCES centro(id), anio INT NOT NULL, mes INT NOT NULL CHECK(mes BETWEEN 1 AND 12), estado VARCHAR(20) NOT NULL CHECK(estado IN ('BORRADOR','ENVIADO','DEVUELTO','APROBADO')), agua_m3 NUMERIC(14,2) CHECK(agua_m3>=0), observaciones VARCHAR(300), enviado_por BIGINT REFERENCES usuario(id), enviado_en TIMESTAMPTZ, version INT NOT NULL DEFAULT 0, UNIQUE(centro_id,anio,mes));
CREATE TABLE IF NOT EXISTS linea_produccion (id BIGSERIAL PRIMARY KEY, parte_id BIGINT NOT NULL REFERENCES parte(id), producto_id BIGINT NOT NULL REFERENCES producto(id), cantidad NUMERIC(14,2) CHECK(cantidad>=0), valor NUMERIC(14,2) CHECK(valor>=0), nombre_producto_historico TEXT NOT NULL, unidad_historica TEXT NOT NULL, precio_historico NUMERIC(10,4) NOT NULL);
CREATE TABLE IF NOT EXISTS revision_parte (id BIGSERIAL PRIMARY KEY, parte_id BIGINT NOT NULL REFERENCES parte(id), fecha TIMESTAMPTZ NOT NULL DEFAULT now(), usuario_id BIGINT NOT NULL REFERENCES usuario(id), resultado VARCHAR(20) NOT NULL, comentario TEXT);
CREATE TABLE IF NOT EXISTS meta_produccion (id BIGSERIAL PRIMARY KEY, producto_id BIGINT NOT NULL REFERENCES producto(id), anio INT NOT NULL, meta_cantidad NUMERIC(14,2) NOT NULL CHECK(meta_cantidad>=0), destino TEXT NOT NULL, UNIQUE(producto_id,anio));
CREATE TABLE IF NOT EXISTS meta_agua (id BIGSERIAL PRIMARY KEY, tipo_unidad_productiva VARCHAR(32) NOT NULL CHECK(tipo_unidad_productiva IN ('CREE','UCTB','LABIOFAM')), anio INT NOT NULL, meta_anual NUMERIC(14,2) NOT NULL CHECK(meta_anual>=0), UNIQUE(tipo_unidad_productiva,anio));
CREATE TABLE IF NOT EXISTS solicitud (id BIGSERIAL PRIMARY KEY, centro_id BIGINT NOT NULL REFERENCES centro(id), anio INT NOT NULL, mes INT NOT NULL, fecha TIMESTAMPTZ NOT NULL DEFAULT now(), usuario_id BIGINT NOT NULL REFERENCES usuario(id), estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE' CHECK(estado IN ('PENDIENTE','ATENDIDA')));
CREATE TABLE IF NOT EXISTS notificacion (id BIGSERIAL PRIMARY KEY, parte_id BIGINT NOT NULL REFERENCES parte(id), tipo TEXT NOT NULL, elemento TEXT NOT NULL, anio INT NOT NULL, mes INT NOT NULL, real_acumulado NUMERIC(14,2) NOT NULL, meta NUMERIC(14,2) NOT NULL, cumplimiento NUMERIC(8,2) NOT NULL, fecha TIMESTAMPTZ NOT NULL DEFAULT now(), leida BOOLEAN NOT NULL DEFAULT FALSE);
CREATE UNIQUE INDEX IF NOT EXISTS uq_notificacion_agua_periodo ON notificacion(tipo,elemento,anio,mes) WHERE tipo='EXCESO_AGUA';
CREATE UNIQUE INDEX IF NOT EXISTS uq_notificacion_producto_periodo ON notificacion(tipo,elemento,anio,mes) WHERE tipo='PRODUCCION_BAJO_META';

-- Refuerzo en la base de las mismas reglas de nombre que aplica el servidor.
DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ck_usuario_nombre_persona')
     AND NOT EXISTS (SELECT 1 FROM usuario WHERE nombre_completo !~ '^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+([ ''-][A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*$') THEN
    ALTER TABLE usuario ADD CONSTRAINT ck_usuario_nombre_persona
      CHECK (nombre_completo ~ '^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+([ ''-][A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)*$');
  END IF;
END $$;

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ck_centro_nombre_letra')
     AND NOT EXISTS (SELECT 1 FROM centro WHERE nombre !~ '[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]') THEN
    ALTER TABLE centro ADD CONSTRAINT ck_centro_nombre_letra
      CHECK (nombre ~ '[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]');
  END IF;
END $$;

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ck_producto_nombre_letra')
     AND NOT EXISTS (SELECT 1 FROM producto WHERE nombre !~ '[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]') THEN
    ALTER TABLE producto ADD CONSTRAINT ck_producto_nombre_letra
      CHECK (nombre ~ '[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]');
  END IF;
END $$;
