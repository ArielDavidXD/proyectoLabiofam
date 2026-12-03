package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.*;

/** Persistencia JDBC de los partes mensuales del centro autenticado. */
public class PartDao {
    private record Product(long id, String name, String unit, BigDecimal price) { }

    public List<Map<String, Object>> list(long centerId, int year) throws SQLException {
        String sql = "SELECT p.id,p.anio,p.mes,p.estado,p.agua_m3,p.observaciones,p.version,p.enviado_en FROM parte p WHERE p.centro_id=? AND p.anio=? ORDER BY p.mes DESC";
        try (Connection c=Database.connect(); PreparedStatement s=c.prepareStatement(sql)) {
            s.setLong(1,centerId); s.setInt(2,year);
            try(ResultSet r=s.executeQuery()) { List<Map<String,Object>> parts=new ArrayList<>(); while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("id",r.getLong("id"));row.put("year",r.getInt("anio"));row.put("month",r.getInt("mes"));row.put("status",r.getString("estado"));row.put("waterM3",r.getBigDecimal("agua_m3"));row.put("observations",r.getString("observaciones"));row.put("version",r.getInt("version"));row.put("sentAt",r.getTimestamp("enviado_en"));parts.add(row);}return parts; }
        }
    }

    public List<Map<String, Object>> pendingRequests(long centerId) throws SQLException {
        String sql = "SELECT id, anio, mes, fecha FROM solicitud WHERE centro_id=? AND estado='PENDIENTE' ORDER BY fecha DESC";
        try (Connection c = Database.connect(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setLong(1, centerId);
            try (ResultSet r = s.executeQuery()) {
                List<Map<String, Object>> list = new ArrayList<>();
                while (r.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", r.getLong("id"));
                    row.put("year", r.getInt("anio"));
                    row.put("month", r.getInt("mes"));
                    row.put("date", r.getTimestamp("fecha"));
                    list.add(row);
                }
                return list;
            }
        }
    }

    public List<Map<String,Object>> products(long centerId) throws SQLException {
        String sql="SELECT p.id,p.nombre,p.unidad,p.precio FROM centro_producto cp JOIN producto p ON p.id=cp.producto_id WHERE cp.centro_id=? AND p.activo=true ORDER BY p.nombre";
        try(Connection c=Database.connect();PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,centerId);try(ResultSet r=s.executeQuery()){List<Map<String,Object>> result=new ArrayList<>();while(r.next()){Map<String,Object> item=new LinkedHashMap<>();item.put("id",r.getLong(1));item.put("name",r.getString(2));item.put("unit",r.getString(3));item.put("price",r.getBigDecimal(4));result.add(item);}return result;}}
    }

    public Map<String,Object> get(long centerId,long partId) throws SQLException {
        String sql = "SELECT p.id, p.anio, p.mes, p.estado, p.agua_m3, p.observaciones, p.version, c.nombre as centro_nombre, " +
            "(SELECT r.comentario FROM revision_parte r WHERE r.parte_id=p.id AND r.resultado='DEVUELTO' ORDER BY r.id DESC LIMIT 1) as comentario_devolucion " +
            "FROM parte p JOIN centro c ON c.id=p.centro_id WHERE p.centro_id=? AND p.id=?";
        try(Connection c=Database.connect();PreparedStatement s=c.prepareStatement(sql)){
            s.setLong(1,centerId);s.setLong(2,partId);try(ResultSet r=s.executeQuery()){
                if(!r.next())return null;
                Map<String,Object> part=new LinkedHashMap<>();
                part.put("id",r.getLong("id"));
                part.put("year",r.getInt("anio"));
                part.put("month",r.getInt("mes"));
                part.put("status",r.getString("estado"));
                part.put("centerName", r.getString("centro_nombre"));
                part.put("returnComment", r.getString("comentario_devolucion"));
                part.put("waterM3",r.getBigDecimal("agua_m3"));
                part.put("observations",r.getString("observaciones"));
                part.put("version",r.getInt("version"));
                part.put("lines",lines(c,partId));
                return part;
            }
        }
    }

    public Map<String,Object> save(long centerId,long userId,Map<?,?> input,boolean submit) throws SQLException {
        int year=Integer.parseInt(value(input,"year"));int month=Integer.parseInt(value(input,"month"));
        Long requestedId=input.get("partId")==null?null:Long.valueOf(value(input,"partId"));
        Integer requestedVersion=input.get("version")==null?null:Integer.valueOf(value(input,"version"));
        BigDecimal water=decimalOrNull(input.get("waterM3"));String observations=input.get("observations")==null?null:value(input,"observations");
        Map<Long,BigDecimal> submittedLines=readInputLines(input.get("lines"));
        try(Connection c=Database.connect()){
            c.setAutoCommit(false);
            try {
                if(!exists(c,"SELECT 1 FROM centro WHERE id=? AND activo=true FOR UPDATE",centerId))throw new IllegalArgumentException("El centro está inactivo.");
                Map<Long,Product> products=activeProducts(c,centerId);
                validateLines(submittedLines,products,submit);
                Long partId=requestedId;String currentState=null;int currentVersion=-1;
                if(partId!=null){
                    try(PreparedStatement select=c.prepareStatement("SELECT estado,version,anio,mes FROM parte WHERE id=? AND centro_id=? FOR UPDATE")){
                        select.setLong(1,partId);select.setLong(2,centerId);
                        try(ResultSet r=select.executeQuery()){
                            if(!r.next())throw new IllegalArgumentException("No se encontró el parte del centro.");
                            currentState=r.getString(1);currentVersion=r.getInt(2);
                            boolean periodChanged=r.getInt(3)!=year||r.getInt(4)!=month;
                            if(periodChanged&& !"BORRADOR".equals(currentState))throw new IllegalArgumentException("Solo se puede cambiar el período de un borrador.");
                            if(periodChanged&&periodExists(c,centerId,year,month,partId))throw new IllegalArgumentException("Ya existe un parte para ese período.");
                        }
                    }
                } else if(periodExists(c,centerId,year,month,null)) {
                    throw new IllegalArgumentException("Ya existe un parte para ese período.");
                }
                if(partId==null){
                    try(PreparedStatement insert=c.prepareStatement("INSERT INTO parte(centro_id,anio,mes,estado,agua_m3,observaciones,version,enviado_por,enviado_en) VALUES (?,?,?,'BORRADOR',?,?,0,NULL,NULL) RETURNING id")){insert.setLong(1,centerId);insert.setInt(2,year);insert.setInt(3,month);insert.setBigDecimal(4,water);insert.setString(5,observations);try(ResultSet r=insert.executeQuery()){r.next();partId=r.getLong(1);}}
                    currentState="BORRADOR";currentVersion=0;
                } else {
                    if(!Set.of("BORRADOR","DEVUELTO").contains(currentState))throw new IllegalArgumentException("El parte no se puede editar en su estado actual.");
                    if(requestedVersion==null||requestedVersion!=currentVersion)throw new ConcurrentModificationException("El parte fue modificado por otra persona.");
                    String nextState=submit?"ENVIADO":currentState;
                    try(PreparedStatement update=c.prepareStatement("UPDATE parte SET anio=?,mes=?,estado=?,agua_m3=?,observaciones=?,version=version+1,enviado_por=CASE WHEN ? THEN ? ELSE enviado_por END,enviado_en=CASE WHEN ? THEN ? ELSE enviado_en END WHERE id=? AND version=?")){
                        update.setInt(1,year);update.setInt(2,month);update.setString(3,nextState);update.setBigDecimal(4,water);update.setString(5,observations);
                        update.setBoolean(6,submit);update.setLong(7,userId);update.setBoolean(8,submit);
                        if(submit)update.setTimestamp(9,new Timestamp(System.currentTimeMillis()));else update.setNull(9,Types.TIMESTAMP_WITH_TIMEZONE);
                        update.setLong(10,partId);update.setInt(11,currentVersion);
                        if(update.executeUpdate()!=1)throw new ConcurrentModificationException("El parte fue modificado por otra persona.");
                    }
                }
                if(submit&&requestedId==null) try(PreparedStatement update=c.prepareStatement("UPDATE parte SET estado='ENVIADO',enviado_por=?,enviado_en=?,version=version+1 WHERE id=? AND version=?")){update.setLong(1,userId);update.setTimestamp(2,new Timestamp(System.currentTimeMillis()));update.setLong(3,partId);update.setInt(4,currentVersion);update.executeUpdate();}
                replaceLines(c,partId,products,submittedLines);
                if(submit)try(PreparedStatement requests=c.prepareStatement("UPDATE solicitud SET estado='ATENDIDA' WHERE centro_id=? AND anio=? AND mes=? AND estado='PENDIENTE'")){requests.setLong(1,centerId);requests.setInt(2,year);requests.setInt(3,month);requests.executeUpdate();}
                c.commit();Map<String,Object> result=new LinkedHashMap<>();result.put("id",partId);result.put("status",submit?"ENVIADO":currentState);result.put("version",currentVersion+(requestedId==null?(submit?1:0):1));return result;
            }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
        }
    }

    public void deleteDraft(long centerId,long partId,int version) throws SQLException {
        try(Connection c=Database.connect()){
            c.setAutoCommit(false);
            try{
                String state;
                int currentVersion;
                try(PreparedStatement select=c.prepareStatement("SELECT estado,version FROM parte WHERE id=? AND centro_id=? FOR UPDATE")){
                    select.setLong(1,partId);select.setLong(2,centerId);
                    try(ResultSet r=select.executeQuery()){
                        if(!r.next())throw new IllegalArgumentException("No se encontró el parte del centro.");
                        state=r.getString(1);currentVersion=r.getInt(2);
                    }
                }
                if(!"BORRADOR".equals(state))throw new IllegalArgumentException("Solo se pueden eliminar borradores.");
                if(version!=currentVersion)throw new ConcurrentModificationException("El parte fue modificado por otra persona.");
                try(PreparedStatement deleteLines=c.prepareStatement("DELETE FROM linea_produccion WHERE parte_id=?")){
                    deleteLines.setLong(1,partId);deleteLines.executeUpdate();
                }
                try(PreparedStatement deletePart=c.prepareStatement("DELETE FROM parte WHERE id=? AND centro_id=? AND version=?")){
                    deletePart.setLong(1,partId);deletePart.setLong(2,centerId);deletePart.setInt(3,version);
                    if(deletePart.executeUpdate()!=1)throw new ConcurrentModificationException("El parte fue modificado por otra persona.");
                }
                c.commit();
            }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
        }
    }

    private boolean periodExists(Connection c,long centerId,int year,int month,Long excludePartId)throws SQLException{
        String sql="SELECT 1 FROM parte WHERE centro_id=? AND anio=? AND mes=?"+(excludePartId==null?"":" AND id<>?");
        try(PreparedStatement s=c.prepareStatement(sql)){
            s.setLong(1,centerId);s.setInt(2,year);s.setInt(3,month);
            if(excludePartId!=null)s.setLong(4,excludePartId);
            try(ResultSet r=s.executeQuery()){return r.next();}
        }
    }

    private List<Map<String,Object>> lines(Connection c,long partId)throws SQLException{
        List<Map<String,Object>> result=new ArrayList<>();try(PreparedStatement s=c.prepareStatement("SELECT l.producto_id,l.nombre_producto_historico,l.unidad_historica,l.cantidad,l.valor,l.precio_historico FROM linea_produccion l WHERE l.parte_id=? ORDER BY l.nombre_producto_historico")){s.setLong(1,partId);try(ResultSet r=s.executeQuery()){while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("productId",r.getLong(1));row.put("productName",r.getString(2));row.put("unit",r.getString(3));row.put("quantity",r.getBigDecimal(4));row.put("value",r.getBigDecimal(5));row.put("price",r.getBigDecimal(6));result.add(row);}}}return result;
    }
    private Map<Long,Product> activeProducts(Connection c,long centerId)throws SQLException{
        Map<Long,Product> result=new LinkedHashMap<>();try(PreparedStatement s=c.prepareStatement("SELECT p.id,p.nombre,p.unidad,p.precio FROM centro_producto cp JOIN producto p ON p.id=cp.producto_id WHERE cp.centro_id=? AND p.activo=true ORDER BY p.nombre")){s.setLong(1,centerId);try(ResultSet r=s.executeQuery()){while(r.next())result.put(r.getLong(1),new Product(r.getLong(1),r.getString(2),r.getString(3),r.getBigDecimal(4)));}}return result;
    }
    private void replaceLines(Connection c,long partId,Map<Long,Product> products,Map<Long,BigDecimal> quantities)throws SQLException{
        try(PreparedStatement d=c.prepareStatement("DELETE FROM linea_produccion WHERE parte_id=?")){d.setLong(1,partId);d.executeUpdate();}
        try(PreparedStatement i=c.prepareStatement("INSERT INTO linea_produccion(parte_id,producto_id,cantidad,valor,nombre_producto_historico,unidad_historica,precio_historico) VALUES (?,?,?,?,?,?,?)")){
            for(Product p:products.values()){BigDecimal quantity=quantities.get(p.id());i.setLong(1,partId);i.setLong(2,p.id());i.setBigDecimal(3,quantity);i.setBigDecimal(4,quantity==null?null:quantity.multiply(p.price()).setScale(2,RoundingMode.HALF_UP));i.setString(5,p.name());i.setString(6,p.unit());i.setBigDecimal(7,p.price());i.addBatch();}i.executeBatch();
        }
    }
    private Map<Long,BigDecimal> readInputLines(Object value){Map<Long,BigDecimal> result=new LinkedHashMap<>();if(value==null)return result;if(!(value instanceof List<?> rows))throw new IllegalArgumentException("Las líneas de producción no son válidas.");for(Object row:rows){if(!(row instanceof Map<?,?> line))throw new IllegalArgumentException("Las líneas de producción no son válidas.");long product=Long.parseLong(value(line,"productId"));if(result.containsKey(product))throw new IllegalArgumentException("Un producto aparece más de una vez.");result.put(product,decimalOrNull(line.get("quantity")));}return result;}
    private void validateLines(Map<Long,BigDecimal> lines,Map<Long,Product> products,boolean submit){if(!products.keySet().containsAll(lines.keySet()))throw new IllegalArgumentException("El parte contiene productos que no están activos o asignados al centro.");if(submit&&(!lines.keySet().containsAll(products.keySet())||lines.values().stream().anyMatch(Objects::isNull)))throw new IllegalArgumentException("Complete la cantidad de todos los productos. Si no hubo producción, escriba 0.");}
    private boolean exists(Connection c,String sql,long id)throws SQLException{try(PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,id);try(ResultSet r=s.executeQuery()){return r.next();}}}
    private BigDecimal decimalOrNull(Object value){if(value==null||value.toString().isBlank())return null;try{return new BigDecimal(value.toString().replace(',','.'));}catch(NumberFormatException ex){throw new IllegalArgumentException("El valor debe ser numérico.");}}
    private String value(Map<?,?> map,String key){Object value=map.get(key);return value==null?"":value.toString();}
}
