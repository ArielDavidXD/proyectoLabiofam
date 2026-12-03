package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import cu.labiofam.shared.enums.ProductiveUnitType;
import cu.labiofam.server.service.PlanCalculator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.*;

/** Acceso transaccional a revisión de partes y seguimiento de entregas. */
public class ReviewDao {
    public List<Map<String,Object>> list(int year,Integer month,Long center,String state)throws SQLException{
        StringBuilder sql=new StringBuilder("SELECT p.id,p.anio,p.mes,p.estado,p.agua_m3,p.observaciones,p.enviado_en,c.id AS centro_id,c.nombre AS centro,EXISTS(SELECT 1 FROM notificacion n WHERE n.parte_id=p.id) AS desviacion FROM parte p JOIN centro c ON c.id=p.centro_id WHERE p.anio=? AND p.estado<>'BORRADOR'");
        if(month!=null)sql.append(" AND p.mes=?");if(center!=null)sql.append(" AND p.centro_id=?");if(state!=null&&!state.equals("TODOS"))sql.append(" AND p.estado=?");sql.append(" ORDER BY p.anio,p.mes,c.nombre");
        try(Connection c=Database.connect();PreparedStatement s=c.prepareStatement(sql.toString())){int i=1;s.setInt(i++,year);if(month!=null)s.setInt(i++,month);if(center!=null)s.setLong(i++,center);if(state!=null&&!state.equals("TODOS"))s.setString(i,state);try(ResultSet r=s.executeQuery()){List<Map<String,Object>> result=new ArrayList<>();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("id",r.getLong("id"));row.put("year",r.getInt("anio"));row.put("month",r.getInt("mes"));row.put("status",r.getString("estado"));row.put("waterM3",r.getBigDecimal("agua_m3"));row.put("observations",r.getString("observaciones"));row.put("sentAt",r.getTimestamp("enviado_en"));row.put("centerId",r.getLong("centro_id"));row.put("center",r.getString("centro"));row.put("deviation",r.getBoolean("desviacion"));result.add(row);}return result;}}
    }
    public Map<String,Object> get(long id)throws SQLException{
        String sql = "SELECT p.id, p.anio, p.mes, p.estado, p.agua_m3, p.observaciones, p.enviado_en, c.nombre AS centro, c.id AS centro_id, " +
                     "u.nombre_completo AS enviado_por, " +
                     "(SELECT u2.nombre_completo FROM revision_parte r JOIN usuario u2 ON u2.id=r.usuario_id WHERE r.parte_id=p.id AND r.resultado='APROBADO' ORDER BY r.id DESC LIMIT 1) AS aprobado_por, " +
                     "(SELECT r.fecha FROM revision_parte r WHERE r.parte_id=p.id AND r.resultado='APROBADO' ORDER BY r.id DESC LIMIT 1) AS aprobado_en " +
                     "FROM parte p JOIN centro c ON c.id=p.centro_id LEFT JOIN usuario u ON u.id=p.enviado_por WHERE p.id=?";
        try(Connection c=Database.connect();PreparedStatement s=c.prepareStatement(sql)){
            s.setLong(1,id);
            try(ResultSet r=s.executeQuery()){
                if(!r.next())return null;
                Map<String,Object> part=new LinkedHashMap<>();
                long centerId = r.getLong("centro_id");
                BigDecimal waterM3 = r.getBigDecimal("agua_m3");
                part.put("id",r.getLong("id"));
                part.put("year",r.getInt("anio"));
                part.put("month",r.getInt("mes"));
                part.put("status",r.getString("estado"));
                part.put("center",r.getString("centro"));
                part.put("centerId",centerId);
                part.put("sentBy", r.getString("enviado_por"));
                part.put("sentAt",r.getTimestamp("enviado_en"));
                part.put("approvedBy", r.getString("aprobado_por"));
                part.put("approvedAt", r.getTimestamp("aprobado_en"));
                part.put("waterM3", waterM3);
                part.put("atypicalWater", isAtypicalWater(c, centerId, id, waterM3));
                part.put("observations",r.getString("observaciones"));
                part.put("lines",partLines(c,id,centerId));
                part.put("reviews",reviews(c,id));
                return part;
            }
        }
    }
    private boolean isAtypicalWater(Connection c, long centerId, long partId, BigDecimal currentWater) throws SQLException {
        if (currentWater == null) return false;
        String sql = "SELECT agua_m3 FROM parte WHERE centro_id=? AND estado='APROBADO' AND id != ? ORDER BY anio DESC, mes DESC LIMIT 12";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setLong(1, centerId);
            s.setLong(2, partId);
            try (ResultSet r = s.executeQuery()) {
                List<BigDecimal> values = new ArrayList<>();
                while (r.next()) {
                    BigDecimal v = r.getBigDecimal(1);
                    if (v != null) values.add(v);
                }
                if (values.size() < 3) return false;
                BigDecimal sum = BigDecimal.ZERO;
                for (BigDecimal v : values) sum = sum.add(v);
                BigDecimal avg = sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
                if (avg.signum() <= 0) return false;
                return currentWater.compareTo(avg.multiply(BigDecimal.valueOf(3))) > 0;
            }
        }
    }
    public List<Map<String,Object>> notificationsForPart(long partId)throws SQLException{try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement("SELECT tipo,elemento,real_acumulado,meta,cumplimiento FROM notificacion WHERE parte_id=? ORDER BY id")){p.setLong(1,partId);try(ResultSet r=p.executeQuery()){List<Map<String,Object>> rows=new ArrayList<>();while(r.next()){Map<String,Object> n=new LinkedHashMap<>();n.put("type",r.getString(1));n.put("element",r.getString(2));n.put("actual",r.getBigDecimal(3));n.put("target",r.getBigDecimal(4));n.put("compliance",r.getBigDecimal(5));rows.add(n);}return rows;}}}
    public void review(long userId,long partId,String action,String comment)throws SQLException{
        String expected=action.equals("APROBAR")?"ENVIADO":action.equals("DEVOLVER")?"ENVIADO":"APROBADO";
        String next=action.equals("APROBAR")?"APROBADO":"DEVUELTO";
        try(Connection c=Database.connect()){c.setAutoCommit(false);try{
            String current;try(PreparedStatement s=c.prepareStatement("SELECT estado FROM parte WHERE id=? FOR UPDATE")){s.setLong(1,partId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("No se encontró el parte.");current=r.getString(1);}}
            if(!current.equals(expected))throw new IllegalStateException("El parte ya no está pendiente de revisión: su estado actual es "+current+".");
            try(PreparedStatement s=c.prepareStatement("UPDATE parte SET estado=?,version=version+1 WHERE id=? AND estado=?")){s.setString(1,next);s.setLong(2,partId);s.setString(3,expected);if(s.executeUpdate()!=1)throw new IllegalStateException("El estado del parte cambió durante la operación.");}
            try(PreparedStatement s=c.prepareStatement("INSERT INTO revision_parte(parte_id,usuario_id,resultado,comentario) VALUES (?,?,?,?)")){s.setLong(1,partId);s.setLong(2,userId);s.setString(3,next);s.setString(4,comment);s.executeUpdate();}
            if(action.equals("APROBAR"))createDeviationNotifications(c,partId);
            c.commit();
        }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}}
    }
    /** CU-04 evaluates water and products in the approval transaction. */
    private void createDeviationNotifications(Connection c,long partId)throws SQLException{
        String unitType;int year;int month;
        String context="SELECT p.anio,p.mes,c.tipo_unidad_productiva FROM parte p JOIN centro c ON c.id=p.centro_id WHERE p.id=?";
        try(PreparedStatement s=c.prepareStatement(context)){s.setLong(1,partId);try(ResultSet r=s.executeQuery()){if(!r.next())return;year=r.getInt(1);month=r.getInt(2);unitType=r.getString(3);}}
        BigDecimalData water=waterTotals(c,unitType,year,month);
        try(PreparedStatement meta=c.prepareStatement("SELECT meta_anual FROM meta_agua WHERE tipo_unidad_productiva=? AND anio=?")){meta.setString(1,unitType);meta.setInt(2,year);try(ResultSet r=meta.executeQuery()){if(r.next()){java.math.BigDecimal annual=r.getBigDecimal(1);java.math.BigDecimal target=periodTarget(annual,month);String label=ProductiveUnitType.fromCode(unitType).label();boolean overNow=target.signum()>0&&water.hasData&&water.value.compareTo(target)>0;boolean wasOverLastMonth=false;if(month>1){BigDecimalData previousWater=waterTotals(c,unitType,year,month-1);java.math.BigDecimal previousTarget=periodTarget(annual,month-1);wasOverLastMonth=previousTarget.signum()>0&&previousWater.hasData&&previousWater.value.compareTo(previousTarget)>0;}if(overNow&&!wasOverLastMonth&&!notificationExists(c,"EXCESO_AGUA",label,year,month)){java.math.BigDecimal compliance=water.value.multiply(java.math.BigDecimal.valueOf(100)).divide(target,java.math.MathContext.DECIMAL128);insertNotification(c,partId,"EXCESO_AGUA",label,year,month,water.value,target,compliance);}}}}
        String products="SELECT DISTINCT pr.id,pr.nombre,mp.meta_cantidad FROM linea_produccion l JOIN parte p ON p.id=l.parte_id JOIN producto pr ON pr.id=l.producto_id LEFT JOIN meta_produccion mp ON mp.producto_id=pr.id AND mp.anio=p.anio WHERE p.id=?";
        try(PreparedStatement s=c.prepareStatement(products)){s.setLong(1,partId);try(ResultSet r=s.executeQuery()){while(r.next()){long productId=r.getLong(1);String productName=r.getString(2);java.math.BigDecimal annual=r.getBigDecimal(3);if(annual==null||annual.signum()<=0||notificationExists(c,"PRODUCCION_BAJO_META",productName,year,month)||!allProductCentersSubmitted(c,productId,year,month))continue;BigDecimalData actual=productTotals(c,productId,year,month);if(!actual.hasData)continue;java.math.BigDecimal period=periodTarget(annual,month);if(period.signum()==0)continue;java.math.BigDecimal compliance=actual.value.multiply(java.math.BigDecimal.valueOf(100)).divide(period,java.math.MathContext.DECIMAL128);if(compliance.compareTo(java.math.BigDecimal.valueOf(100))<0)insertNotification(c,partId,"PRODUCCION_BAJO_META",productName,year,month,actual.value,period,compliance);}}}
    }
    private java.math.BigDecimal periodTarget(java.math.BigDecimal annual,int month){return annual.multiply(java.math.BigDecimal.valueOf(month)).divide(java.math.BigDecimal.valueOf(12),java.math.MathContext.DECIMAL128);}
    private record BigDecimalData(java.math.BigDecimal value,boolean hasData){}
    private BigDecimalData waterTotals(Connection c,String unitType,int year,int month)throws SQLException{String sql="SELECT coalesce(sum(p.agua_m3),0),count(*) FROM parte p JOIN centro ce ON ce.id=p.centro_id WHERE ce.tipo_unidad_productiva=? AND p.anio=? AND p.mes<=? AND p.estado='APROBADO'";try(PreparedStatement s=c.prepareStatement(sql)){s.setString(1,unitType);s.setInt(2,year);s.setInt(3,month);try(ResultSet r=s.executeQuery()){r.next();return new BigDecimalData(r.getBigDecimal(1),r.getLong(2)>0);}}}
    private BigDecimalData productTotals(Connection c,long product,int year,int month)throws SQLException{String sql="SELECT coalesce(sum(l.cantidad),0),count(*) FROM linea_produccion l JOIN parte p ON p.id=l.parte_id WHERE l.producto_id=? AND p.anio=? AND p.mes<=? AND p.estado='APROBADO'";try(PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,product);s.setInt(2,year);s.setInt(3,month);try(ResultSet r=s.executeQuery()){r.next();return new BigDecimalData(r.getBigDecimal(1),r.getLong(2)>0);}}}
    private boolean allProductCentersSubmitted(Connection c,long product,int year,int month)throws SQLException{String sql="SELECT NOT EXISTS(SELECT 1 FROM centro ce JOIN centro_producto cp ON cp.centro_id=ce.id WHERE cp.producto_id=? AND ce.activo=true AND NOT EXISTS(SELECT 1 FROM parte p WHERE p.centro_id=ce.id AND p.anio=? AND p.mes=? AND p.estado='APROBADO'))";try(PreparedStatement s=c.prepareStatement(sql)){s.setLong(1,product);s.setInt(2,year);s.setInt(3,month);try(ResultSet r=s.executeQuery()){r.next();return r.getBoolean(1);}}}
    private boolean notificationExists(Connection c,String type,String element,int year,Integer month)throws SQLException{String sql="SELECT 1 FROM notificacion WHERE tipo=? AND elemento=? AND anio=?"+(month==null?"":" AND mes=?")+" LIMIT 1";try(PreparedStatement s=c.prepareStatement(sql)){s.setString(1,type);s.setString(2,element);s.setInt(3,year);if(month!=null)s.setInt(4,month);try(ResultSet r=s.executeQuery()){return r.next();}}}
    private void insertNotification(Connection c,long partId,String type,String element,int year,int month,java.math.BigDecimal actual,java.math.BigDecimal target,java.math.BigDecimal compliance)throws SQLException{try(PreparedStatement s=c.prepareStatement("INSERT INTO notificacion(parte_id,tipo,elemento,anio,mes,real_acumulado,meta,cumplimiento) VALUES (?,?,?,?,?,?,?,?)")){s.setLong(1,partId);s.setString(2,type);s.setString(3,element);s.setInt(4,year);s.setInt(5,month);s.setBigDecimal(6,actual);s.setBigDecimal(7,target);s.setBigDecimal(8,compliance);s.executeUpdate();}}
    public List<Map<String,Object>> followUp(int year,int month)throws SQLException{
        String sql="SELECT c.id,c.nombre,p.estado,s.fecha AS solicitud_fecha,s.id AS solicitud_id FROM centro c LEFT JOIN parte p ON p.centro_id=c.id AND p.anio=? AND p.mes=? LEFT JOIN solicitud s ON s.centro_id=c.id AND s.anio=? AND s.mes=? AND s.estado='PENDIENTE' WHERE c.activo=true ORDER BY c.nombre";
        try(Connection c=Database.connect();PreparedStatement s=c.prepareStatement(sql)){s.setInt(1,year);s.setInt(2,month);s.setInt(3,year);s.setInt(4,month);try(ResultSet r=s.executeQuery()){List<Map<String,Object>> rows=new ArrayList<>();while(r.next()){String status=r.getString("estado");Map<String,Object> item=new LinkedHashMap<>();item.put("centerId",r.getLong("id"));item.put("center",r.getString("nombre"));item.put("status",status==null||status.equals("BORRADOR")?"SIN_ENVIAR":status);item.put("requestPending",r.getObject("solicitud_id")!=null);item.put("requestDate",r.getTimestamp("solicitud_fecha"));rows.add(item);}return rows;}}
    }
    public void request(long userId,long centerId,int year,int month)throws SQLException{
        try(Connection c=Database.connect()){c.setAutoCommit(false);try{
            try(PreparedStatement s=c.prepareStatement("SELECT id FROM centro WHERE id=? AND activo=true FOR UPDATE")){s.setLong(1,centerId);try(ResultSet r=s.executeQuery()){if(!r.next())throw new IllegalArgumentException("El centro no está activo.");}}
            try(PreparedStatement s=c.prepareStatement("SELECT estado FROM parte WHERE centro_id=? AND anio=? AND mes=? FOR UPDATE")){s.setLong(1,centerId);s.setInt(2,year);s.setInt(3,month);try(ResultSet r=s.executeQuery()){if(r.next()&&!r.getString(1).equals("BORRADOR"))throw new IllegalArgumentException("No se puede reclamar un parte que ya fue enviado.");}}
            try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM solicitud WHERE centro_id=? AND anio=? AND mes=? AND estado='PENDIENTE' LIMIT 1")){s.setLong(1,centerId);s.setInt(2,year);s.setInt(3,month);try(ResultSet r=s.executeQuery()){if(r.next())throw new IllegalStateException("Ya existe una solicitud pendiente para ese centro y período.");}}
            try(PreparedStatement s=c.prepareStatement("INSERT INTO solicitud(centro_id,anio,mes,usuario_id,estado) VALUES (?,?,?,?,'PENDIENTE')")){s.setLong(1,centerId);s.setInt(2,year);s.setInt(3,month);s.setLong(4,userId);s.executeUpdate();}c.commit();
        }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}}
    }
    private List<Map<String,Object>> partLines(Connection c,long partId,long centerId)throws SQLException{
        String q="SELECT l.producto_id, l.nombre_producto_historico,l.unidad_historica,l.cantidad,l.valor FROM linea_produccion l WHERE l.parte_id=? ORDER BY l.nombre_producto_historico";
        try(PreparedStatement s=c.prepareStatement(q)){
            s.setLong(1,partId);
            try(ResultSet r=s.executeQuery()){
                List<Map<String,Object>> rows=new ArrayList<>();
                while(r.next()){
                    long productId = r.getLong(1);
                    BigDecimal qty = r.getBigDecimal(4);
                    boolean atypical = isAtypicalProduct(c, centerId, partId, productId, qty);
                    Map<String,Object> row=new LinkedHashMap<>();
                    row.put("productId", productId);
                    row.put("product",r.getString(2));
                    row.put("unit",r.getString(3));
                    row.put("quantity",qty);
                    row.put("value",r.getBigDecimal(5));
                    row.put("atypical", atypical);
                    rows.add(row);
                }
                return rows;
            }
        }
    }
    private boolean isAtypicalProduct(Connection c, long centerId, long partId, long productId, BigDecimal currentQty) throws SQLException {
        if (currentQty == null) return false;
        String sql = "SELECT l.cantidad FROM linea_produccion l JOIN parte p ON p.id=l.parte_id WHERE p.centro_id=? AND l.producto_id=? AND p.estado='APROBADO' AND p.id != ? ORDER BY p.anio DESC, p.mes DESC LIMIT 12";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setLong(1, centerId);
            s.setLong(2, productId);
            s.setLong(3, partId);
            try (ResultSet r = s.executeQuery()) {
                List<BigDecimal> values = new ArrayList<>();
                while (r.next()) {
                    BigDecimal v = r.getBigDecimal(1);
                    if (v != null) values.add(v);
                }
                if (values.size() < 3) return false;
                BigDecimal sum = BigDecimal.ZERO;
                for (BigDecimal v : values) sum = sum.add(v);
                BigDecimal avg = sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
                if (avg.signum() <= 0) return false;
                return currentQty.compareTo(avg.multiply(BigDecimal.valueOf(3))) > 0;
            }
        }
    }
    private List<Map<String,Object>> reviews(Connection c,long id)throws SQLException{try(PreparedStatement s=c.prepareStatement("SELECT r.fecha,r.resultado,r.comentario,u.nombre_completo FROM revision_parte r JOIN usuario u ON u.id=r.usuario_id WHERE r.parte_id=? ORDER BY r.fecha")){s.setLong(1,id);try(ResultSet r=s.executeQuery()){List<Map<String,Object>> rows=new ArrayList<>();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("date",r.getTimestamp(1));row.put("result",r.getString(2));row.put("comment",r.getString(3));row.put("reviewer",r.getString(4));rows.add(row);}return rows;}}}
}
