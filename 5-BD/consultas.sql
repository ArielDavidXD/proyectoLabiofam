-- Consultas SQL activas en server/src/main/java, agrupadas por fuente.
-- Parámetros ? son placeholders JDBC; sustituirlos por PreparedStatement.
-- Los marcadores entre corchetes indican cláusulas/columnas condicionales del código.
-- Este archivo documenta el SQL del servidor; no se ejecuta como script de migración.


-- ===== ServerMain =====
-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:58
SELECT u.id, u.usuario, u.nombre_completo, u.contrasena_hash, u.rol, u.centro_id, u.activo, ce.activo AS centro_activo, ce.nombre AS centro_nombre FROM usuario u LEFT JOIN centro ce ON ce.id=u.centro_id WHERE u.usuario=?;

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:103
SELECT count(*) FROM solicitud WHERE centro_id=? AND estado='PENDIENTE';

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:107
SELECT count(*) FROM parte WHERE centro_id=? AND estado='DEVUELTO';

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:120
SELECT count(*) FROM parte WHERE estado='ENVIADO';

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:129
SELECT count(*) FROM notificacion WHERE leida=false;

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:161
LOCK TABLE usuario IN EXCLUSIVE MODE;

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:162
SELECT 1 FROM usuario WHERE rol='ADMINISTRADOR' LIMIT 1;

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:163
INSERT INTO usuario(nombre_completo,usuario,contrasena_hash,rol,activo) VALUES (?,?,?,'ADMINISTRADOR',true);

-- server/src/main/java/cu/labiofam/server/app/ServerMain.java:173
SELECT 1 FROM usuario WHERE rol='ADMINISTRADOR' LIMIT 1;


-- ===== CatalogDao =====
-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:13
SELECT c.id,c.nombre,c.tipo_unidad_productiva,c.activo FROM centro c ORDER BY c.nombre;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:14
SELECT p.id,p.nombre,p.unidad,p.precio,p.origen,p.activo,EXISTS(SELECT 1 FROM linea_produccion l WHERE l.producto_id=p.id) AS tiene_partes FROM producto p ORDER BY p.nombre;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:62
SELECT 1 FROM linea_produccion WHERE producto_id=? LIMIT 1;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:63
SELECT unidad FROM producto WHERE id=? FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:67
INSERT INTO producto(nombre,unidad,precio,origen) VALUES (?,?,?,?);

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:68
UPDATE producto SET nombre=?,unidad=?,precio=?,origen=? WHERE id=?;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:74
INSERT INTO centro(nombre,tipo_unidad_productiva) VALUES (?,?);

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:75
UPDATE centro SET nombre=?,tipo_unidad_productiva=? WHERE id=?;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:77
DELETE FROM centro_producto WHERE centro_id=?;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:81
SELECT 1 FROM producto WHERE id=? AND activo=true;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:82
INSERT INTO centro_producto(centro_id,producto_id) VALUES (?,?);

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:90
SELECT 1 FROM parte WHERE centro_id=? AND estado='ENVIADO' LIMIT 1;

-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java:100
SELECT producto_id FROM centro_producto WHERE centro_id=? ORDER BY producto_id;


-- ===== desactivar) =====
-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java (activar/desactivar):92
UPDATE <centro|producto> SET activo=? WHERE id=?;


-- ===== CatalogDao =====
-- server/src/main/java/cu/labiofam/server/dao/CatalogDao.java (lastId):104
SELECT currval(pg_get_serial_sequence('<centro|producto>','id'));


-- ===== NotificationDao =====
-- server/src/main/java/cu/labiofam/server/dao/NotificationDao.java:17
UPDATE notificacion SET leida=true WHERE id=? RETURNING id,tipo,elemento,anio,mes,real_acumulado,meta,cumplimiento,fecha,leida;

-- server/src/main/java/cu/labiofam/server/dao/NotificationDao.java (lista dinámica):12
SELECT id,tipo,elemento,anio,mes,real_acumulado,meta,cumplimiento,fecha,leida FROM notificacion [WHERE leida=true para LEIDAS | WHERE leida=false para NO_LEIDAS | sin WHERE para TODAS] ORDER BY fecha DESC,id DESC;


-- ===== PartDao =====
-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:14
SELECT p.id,p.anio,p.mes,p.estado,p.agua_m3,p.observaciones,p.version,p.enviado_en FROM parte p WHERE p.centro_id=? AND p.anio=? ORDER BY p.mes DESC;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:22
SELECT id, anio, mes, fecha FROM solicitud WHERE centro_id=? AND estado='PENDIENTE' ORDER BY fecha DESC;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:41
SELECT p.id,p.nombre,p.unidad,p.precio FROM centro_producto cp JOIN producto p ON p.id=cp.producto_id WHERE cp.centro_id=? AND p.activo=true ORDER BY p.nombre;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:46
SELECT p.id, p.anio, p.mes, p.estado, p.agua_m3, p.observaciones, p.version, c.nombre as centro_nombre, (SELECT r.comentario FROM revision_parte r WHERE r.parte_id=p.id AND r.resultado='DEVUELTO' ORDER BY r.id DESC LIMIT 1) as comentario_devolucion FROM parte p JOIN centro c ON c.id=p.centro_id WHERE p.centro_id=? AND p.id=?;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:77
SELECT 1 FROM centro WHERE id=? AND activo=true FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:82
SELECT estado,version,anio,mes FROM parte WHERE id=? AND centro_id=? FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:96
INSERT INTO parte(centro_id,anio,mes,estado,agua_m3,observaciones,version,enviado_por,enviado_en) VALUES (?,?,?,'BORRADOR',?,?,0,NULL,NULL) RETURNING id;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:102
UPDATE parte SET anio=?,mes=?,estado=?,agua_m3=?,observaciones=?,version=version+1,enviado_por=CASE WHEN ? THEN ? ELSE enviado_por END,enviado_en=CASE WHEN ? THEN ? ELSE enviado_en END WHERE id=? AND version=?;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:110
UPDATE parte SET estado='ENVIADO',enviado_por=?,enviado_en=?,version=version+1 WHERE id=? AND version=?;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:112
UPDATE solicitud SET estado='ATENDIDA' WHERE centro_id=? AND anio=? AND mes=? AND estado='PENDIENTE';

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:124
SELECT estado,version FROM parte WHERE id=? AND centro_id=? FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:133
DELETE FROM linea_produccion WHERE parte_id=?;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:136
DELETE FROM parte WHERE id=? AND centro_id=? AND version=?;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:155
SELECT l.producto_id,l.nombre_producto_historico,l.unidad_historica,l.cantidad,l.valor,l.precio_historico FROM linea_produccion l WHERE l.parte_id=? ORDER BY l.nombre_producto_historico;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:158
SELECT p.id,p.nombre,p.unidad,p.precio FROM centro_producto cp JOIN producto p ON p.id=cp.producto_id WHERE cp.centro_id=? AND p.activo=true ORDER BY p.nombre;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:161
DELETE FROM linea_produccion WHERE parte_id=?;

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java:162
INSERT INTO linea_produccion(parte_id,producto_id,cantidad,valor,nombre_producto_historico,unidad_historica,precio_historico) VALUES (?,?,?,?,?,?,?);

-- server/src/main/java/cu/labiofam/server/dao/PartDao.java (periodExists):146
SELECT 1 FROM parte WHERE centro_id=? AND anio=? AND mes=? [AND id<>? si se excluye el parte editado];


-- ===== PlanDao =====
-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java:11
SELECT m.id,m.producto_id AS element_id,p.nombre AS element,p.unidad,m.anio AS year,m.meta_cantidad AS target,m.destino AS destination,(m.meta_cantidad*p.precio) AS value FROM meta_produccion m JOIN producto p ON p.id=m.producto_id WHERE (?=0 OR m.anio=?) ORDER BY p.nombre,m.anio;

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java:11
SELECT m.id,m.tipo_unidad_productiva,CASE m.tipo_unidad_productiva WHEN 'LABIOFAM' THEN 'Centro de producción LABIOFAM' ELSE m.tipo_unidad_productiva END AS element, 'm³' AS unidad,m.anio AS year,m.meta_anual AS target FROM meta_agua m WHERE (?=0 OR m.anio=?) ORDER BY m.tipo_unidad_productiva,m.anio;

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java:16
INSERT INTO meta_produccion(producto_id,anio,meta_cantidad,destino) VALUES (?,?,?,?);

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java:16
UPDATE meta_produccion SET meta_cantidad=?,destino=? WHERE id=?;

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java:17
INSERT INTO meta_agua(tipo_unidad_productiva,anio,meta_anual) VALUES (?,?,?);

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java:17
UPDATE meta_agua SET meta_anual=? WHERE id=?;

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java (comparación de agua):24
SELECT u.codigo AS element_id,u.nombre AS element,'m³' AS unidad,coalesce(a.real,0) AS actual,coalesce(a.part_count,0) AS part_count,m.meta_anual AS annual_target
FROM (VALUES ('CREE','CREE'),('UCTB','UCTB'),('LABIOFAM','Centro de producción LABIOFAM')) AS u(codigo,nombre)
LEFT JOIN meta_agua m ON m.tipo_unidad_productiva=u.codigo AND m.anio=?
LEFT JOIN (SELECT ce.tipo_unidad_productiva,sum(pa.agua_m3) AS real,count(DISTINCT pa.id) AS part_count FROM parte pa JOIN centro ce ON ce.id=pa.centro_id WHERE pa.anio=? AND pa.mes<=? AND pa.estado='APROBADO' GROUP BY ce.tipo_unidad_productiva) a ON a.tipo_unidad_productiva=u.codigo
[WHERE u.codigo=?] ORDER BY u.codigo;

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java (comparación de producción):23
SELECT p.id AS element_id,p.nombre AS element,p.unidad,coalesce(a.real,0) AS actual,coalesce(a.part_count,0) AS part_count,m.meta_cantidad AS annual_target
FROM producto p LEFT JOIN meta_produccion m ON m.producto_id=p.id AND m.anio=?
LEFT JOIN (SELECT l.producto_id,sum(l.cantidad) AS real,count(DISTINCT pa.id) AS part_count FROM linea_produccion l JOIN parte pa ON pa.id=l.parte_id WHERE pa.anio=? AND pa.mes<=? AND pa.estado='APROBADO' GROUP BY l.producto_id) a ON a.producto_id=p.id
WHERE p.activo=true [AND p.id=?] ORDER BY p.nombre;

-- server/src/main/java/cu/labiofam/server/dao/PlanDao.java (delete):20
DELETE FROM <meta_produccion|meta_agua> WHERE id=?;


-- ===== ReportDao =====
-- server/src/main/java/cu/labiofam/server/dao/ReportDao.java (production):12
SELECT pr.nombre AS element, pr.unidad AS unit, [sum(l.cantidad) FILTER (WHERE pa.mes=<m>) AS m<m> por cada mes de 1 a ?], sum(l.cantidad) AS total
FROM producto pr JOIN linea_produccion l ON l.producto_id=pr.id JOIN parte pa ON pa.id=l.parte_id
WHERE pa.estado='APROBADO' AND pa.anio=? AND pa.mes<=? [AND pr.id=?] [AND pa.centro_id=?]
GROUP BY pr.id,pr.nombre,pr.unidad ORDER BY pr.nombre;

-- server/src/main/java/cu/labiofam/server/dao/ReportDao.java (water):15
SELECT ce.nombre AS element, 'm³' AS unit, [sum(pa.agua_m3) FILTER (WHERE pa.mes=<m>) AS m<m> por cada mes de 1 a ?], sum(pa.agua_m3) AS total
FROM centro ce JOIN parte pa ON pa.centro_id=ce.id
WHERE pa.estado='APROBADO' AND pa.anio=? AND pa.mes<=? [AND ce.id=?]
GROUP BY ce.id,ce.nombre ORDER BY ce.nombre;


-- ===== ReviewDao =====
-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:19
SELECT p.id, p.anio, p.mes, p.estado, p.agua_m3, p.observaciones, p.enviado_en, c.nombre AS centro, c.id AS centro_id, u.nombre_completo AS enviado_por, (SELECT u2.nombre_completo FROM revision_parte r JOIN usuario u2 ON u2.id=r.usuario_id WHERE r.parte_id=p.id AND r.resultado='APROBADO' ORDER BY r.id DESC LIMIT 1) AS aprobado_por, (SELECT r.fecha FROM revision_parte r WHERE r.parte_id=p.id AND r.resultado='APROBADO' ORDER BY r.id DESC LIMIT 1) AS aprobado_en FROM parte p JOIN centro c ON c.id=p.centro_id LEFT JOIN usuario u ON u.id=p.enviado_por WHERE p.id=?;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:52
SELECT agua_m3 FROM parte WHERE centro_id=? AND estado='APROBADO' AND id != ? ORDER BY anio DESC, mes DESC LIMIT 12;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:71
SELECT tipo,elemento,real_acumulado,meta,cumplimiento FROM notificacion WHERE parte_id=? ORDER BY id;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:76
SELECT estado FROM parte WHERE id=? FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:78
UPDATE parte SET estado=?,version=version+1 WHERE id=? AND estado=?;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:79
INSERT INTO revision_parte(parte_id,usuario_id,resultado,comentario) VALUES (?,?,?,?);

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:87
SELECT p.anio,p.mes,c.tipo_unidad_productiva FROM parte p JOIN centro c ON c.id=p.centro_id WHERE p.id=?;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:90
SELECT meta_anual FROM meta_agua WHERE tipo_unidad_productiva=? AND anio=?;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:91
SELECT DISTINCT pr.id,pr.nombre,mp.meta_cantidad FROM linea_produccion l JOIN parte p ON p.id=l.parte_id JOIN producto pr ON pr.id=l.producto_id LEFT JOIN meta_produccion mp ON mp.producto_id=pr.id AND mp.anio=p.anio WHERE p.id=?;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:96
SELECT coalesce(sum(p.agua_m3),0),count(*) FROM parte p JOIN centro ce ON ce.id=p.centro_id WHERE ce.tipo_unidad_productiva=? AND p.anio=? AND p.mes<=? AND p.estado='APROBADO';

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:97
SELECT coalesce(sum(l.cantidad),0),count(*) FROM linea_produccion l JOIN parte p ON p.id=l.parte_id WHERE l.producto_id=? AND p.anio=? AND p.mes<=? AND p.estado='APROBADO';

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:98
SELECT NOT EXISTS(SELECT 1 FROM centro ce JOIN centro_producto cp ON cp.centro_id=ce.id WHERE cp.producto_id=? AND ce.activo=true AND NOT EXISTS(SELECT 1 FROM parte p WHERE p.centro_id=ce.id AND p.anio=? AND p.mes=? AND p.estado='APROBADO'));

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:99
SELECT 1 FROM notificacion WHERE tipo=? AND elemento=? AND anio=?;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:100
INSERT INTO notificacion(parte_id,tipo,elemento,anio,mes,real_acumulado,meta,cumplimiento) VALUES (?,?,?,?,?,?,?,?);

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:102
SELECT c.id,c.nombre,p.estado,s.fecha AS solicitud_fecha,s.id AS solicitud_id FROM centro c LEFT JOIN parte p ON p.centro_id=c.id AND p.anio=? AND p.mes=? LEFT JOIN solicitud s ON s.centro_id=c.id AND s.anio=? AND s.mes=? AND s.estado='PENDIENTE' WHERE c.activo=true ORDER BY c.nombre;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:107
SELECT id FROM centro WHERE id=? AND activo=true FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:108
SELECT estado FROM parte WHERE centro_id=? AND anio=? AND mes=? FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:109
SELECT 1 FROM solicitud WHERE centro_id=? AND anio=? AND mes=? AND estado='PENDIENTE' LIMIT 1;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:110
INSERT INTO solicitud(centro_id,anio,mes,usuario_id,estado) VALUES (?,?,?,?,'PENDIENTE');

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:114
SELECT l.producto_id, l.nombre_producto_historico,l.unidad_historica,l.cantidad,l.valor FROM linea_produccion l WHERE l.parte_id=? ORDER BY l.nombre_producto_historico;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:138
SELECT l.cantidad FROM linea_produccion l JOIN parte p ON p.id=l.parte_id WHERE p.centro_id=? AND l.producto_id=? AND p.estado='APROBADO' AND p.id != ? ORDER BY p.anio DESC, p.mes DESC LIMIT 12;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java:158
SELECT r.fecha,r.resultado,r.comentario,u.nombre_completo FROM revision_parte r JOIN usuario u ON u.id=r.usuario_id WHERE r.parte_id=? ORDER BY r.fecha;

-- server/src/main/java/cu/labiofam/server/dao/ReviewDao.java (lista dinámica):14
SELECT p.id,p.anio,p.mes,p.estado,p.agua_m3,p.observaciones,p.enviado_en,c.id AS centro_id,c.nombre AS centro,EXISTS(SELECT 1 FROM notificacion n WHERE n.parte_id=p.id) AS desviacion
FROM parte p JOIN centro c ON c.id=p.centro_id WHERE p.anio=? AND p.estado<>'BORRADOR' [AND p.mes=?] [AND p.centro_id=?] [AND p.estado=? si estado != TODOS]
ORDER BY p.anio,p.mes,c.nombre;


-- ===== UserDao =====
-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:11
SELECT u.id,u.nombre_completo,u.usuario,u.rol,u.centro_id,c.nombre AS centro,u.activo FROM usuario u LEFT JOIN centro c ON c.id=u.centro_id ORDER BY u.nombre_completo;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:19
SELECT id,nombre FROM centro WHERE activo=true ORDER BY nombre;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:23
SELECT 1 FROM centro WHERE id=? AND activo=true;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:26
INSERT INTO usuario(nombre_completo,usuario,contrasena_hash,rol,centro_id,activo) VALUES (?,?,?,?,?,true);

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:31
UPDATE usuario SET nombre_completo=?,rol=?,centro_id=? WHERE id=?;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:36
UPDATE usuario SET contrasena_hash=? WHERE id=?;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:41
SELECT rol,activo FROM usuario WHERE id=? FOR UPDATE;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:45
LOCK TABLE usuario IN EXCLUSIVE MODE;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:46
SELECT count(*) FROM usuario WHERE rol='ADMINISTRADOR' AND activo=true;

-- server/src/main/java/cu/labiofam/server/dao/UserDao.java:49
UPDATE usuario SET activo=? WHERE id=?;
