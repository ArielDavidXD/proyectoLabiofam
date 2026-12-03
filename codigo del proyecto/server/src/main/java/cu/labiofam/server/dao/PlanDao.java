package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** Persistencia de metas y agregados de comparación sobre partes aprobados. */
public final class PlanDao {
    public List<Map<String,Object>> list(String kind,int year)throws SQLException{
        String sql=kind.equals("production")?"SELECT m.id,m.producto_id AS element_id,p.nombre AS element,p.unidad,m.anio AS year,m.meta_cantidad AS target,m.destino AS destination,(m.meta_cantidad*p.precio) AS value FROM meta_produccion m JOIN producto p ON p.id=m.producto_id WHERE (?=0 OR m.anio=?) ORDER BY p.nombre,m.anio":"SELECT m.id,m.tipo_unidad_productiva,CASE m.tipo_unidad_productiva WHEN 'LABIOFAM' THEN 'Centro de producción LABIOFAM' ELSE m.tipo_unidad_productiva END AS element, 'm³' AS unidad,m.anio AS year,m.meta_anual AS target FROM meta_agua m WHERE (?=0 OR m.anio=?) ORDER BY m.tipo_unidad_productiva,m.anio";
        return query(sql,year,year);
    }
    public void save(String kind,Long id,Map<?,?> data)throws SQLException{
        try(Connection c=Database.connect()){
            if(kind.equals("production")){String sql=id==null?"INSERT INTO meta_produccion(producto_id,anio,meta_cantidad,destino) VALUES (?,?,?,?)":"UPDATE meta_produccion SET meta_cantidad=?,destino=? WHERE id=?";try(PreparedStatement p=c.prepareStatement(sql)){if(id==null){p.setLong(1,number(data,"elementId"));p.setInt(2,number(data,"year").intValue());p.setBigDecimal(3,decimal(data,"target"));p.setString(4,text(data,"destination"));}else{p.setBigDecimal(1,decimal(data,"target"));p.setString(2,text(data,"destination"));p.setLong(3,id);}int changed=p.executeUpdate();if(id!=null&&changed==0)throw new IllegalArgumentException("La meta ya no existe o fue modificada por otra persona.");}}
            else {String sql=id==null?"INSERT INTO meta_agua(tipo_unidad_productiva,anio,meta_anual) VALUES (?,?,?)":"UPDATE meta_agua SET meta_anual=? WHERE id=?";try(PreparedStatement p=c.prepareStatement(sql)){if(id==null){p.setString(1,text(data,"tipo_unidad_productiva"));p.setInt(2,number(data,"year").intValue());p.setBigDecimal(3,decimal(data,"target"));}else{p.setBigDecimal(1,decimal(data,"target"));p.setLong(2,id);}int changed=p.executeUpdate();if(id!=null&&changed==0)throw new IllegalArgumentException("La meta ya no existe o fue modificada por otra persona.");}}
        }
    }
    public void delete(String kind,long id)throws SQLException{String table=kind.equals("production")?"meta_produccion":"meta_agua";try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement("DELETE FROM "+table+" WHERE id=?")){p.setLong(1,id);if(p.executeUpdate()==0)throw new IllegalArgumentException("La meta ya no existe o fue modificada por otra persona.");}}
    public List<Map<String,Object>> compare(String kind,int year,int month,String elementId)throws SQLException{
        String sql;
        if(kind.equals("production"))sql="SELECT p.id AS element_id,p.nombre AS element,p.unidad,coalesce(a.real,0) AS actual,coalesce(a.part_count,0) AS part_count,m.meta_cantidad AS annual_target FROM producto p LEFT JOIN meta_produccion m ON m.producto_id=p.id AND m.anio=? LEFT JOIN (SELECT l.producto_id,sum(l.cantidad) AS real,count(DISTINCT pa.id) AS part_count FROM linea_produccion l JOIN parte pa ON pa.id=l.parte_id WHERE pa.anio=? AND pa.mes<=? AND pa.estado='APROBADO' GROUP BY l.producto_id) a ON a.producto_id=p.id WHERE p.activo=true"+(elementId==null?"":" AND p.id=?")+" ORDER BY p.nombre";
        else sql="SELECT u.codigo AS element_id,u.nombre AS element,'m³' AS unidad,coalesce(a.real,0) AS actual,coalesce(a.part_count,0) AS part_count,m.meta_anual AS annual_target FROM (VALUES ('CREE','CREE'),('UCTB','UCTB'),('LABIOFAM','Centro de producción LABIOFAM')) AS u(codigo,nombre) LEFT JOIN meta_agua m ON m.tipo_unidad_productiva=u.codigo AND m.anio=? LEFT JOIN (SELECT ce.tipo_unidad_productiva,sum(pa.agua_m3) AS real,count(DISTINCT pa.id) AS part_count FROM parte pa JOIN centro ce ON ce.id=pa.centro_id WHERE pa.anio=? AND pa.mes<=? AND pa.estado='APROBADO' GROUP BY ce.tipo_unidad_productiva) a ON a.tipo_unidad_productiva=u.codigo"+(elementId==null?"":" WHERE u.codigo=?")+" ORDER BY u.codigo";
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,year);p.setInt(2,year);p.setInt(3,month);if(elementId!=null){if(kind.equals("production"))p.setLong(4,Long.parseLong(elementId));else p.setString(4,elementId);}try(ResultSet r=p.executeQuery()){List<Map<String,Object>> rows=new ArrayList<>();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("elementId",r.getString("element_id"));row.put("element",r.getString("element"));row.put("unit",r.getString("unidad"));row.put("actual",r.getBigDecimal("actual"));row.put("hasData",r.getLong("part_count")>0);row.put("annualTarget",r.getBigDecimal("annual_target"));rows.add(row);}return rows;}}
    }
    private List<Map<String,Object>> query(String sql,int year,int year2)throws SQLException{try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,year);p.setInt(2,year2);try(ResultSet r=p.executeQuery()){List<Map<String,Object>> rows=new ArrayList<>();ResultSetMetaData m=r.getMetaData();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=m.getColumnCount();i++)row.put(m.getColumnLabel(i),r.getObject(i));rows.add(row);}return rows;}}}
    private Long number(Map<?,?> d,String key){return Long.valueOf(String.valueOf(d.get(key)));}private String text(Map<?,?> d,String key){return String.valueOf(d.get(key));}private BigDecimal decimal(Map<?,?> d,String key){return new BigDecimal(text(d,key));}
}
