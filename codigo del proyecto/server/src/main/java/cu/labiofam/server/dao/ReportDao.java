package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import java.sql.*;
import java.util.*;

/** Consultas de reportes basadas exclusivamente en partes aprobados. */
public final class ReportDao {
    public Map<String,Object> filters()throws SQLException{Map<String,Object> result=new LinkedHashMap<>();result.put("products",simple("SELECT id,nombre FROM producto WHERE activo=true ORDER BY nombre"));result.put("centers",simple("SELECT id,nombre FROM centro WHERE activo=true ORDER BY nombre"));return result;}
    private List<Map<String,Object>> simple(String sql)throws SQLException{try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){List<Map<String,Object>> rows=new ArrayList<>();while(r.next())rows.add(Map.of("id",r.getLong(1),"name",r.getString(2)));return rows;}}
    public List<Map<String,Object>> production(int year,int month,Long product,Long center)throws SQLException{
        StringBuilder sql=new StringBuilder("SELECT pr.nombre AS element,pr.unidad AS unit");for(int m=1;m<=month;m++)sql.append(",sum(l.cantidad) FILTER (WHERE pa.mes=").append(m).append(") AS m").append(m);sql.append(",sum(l.cantidad) AS total FROM producto pr JOIN linea_produccion l ON l.producto_id=pr.id JOIN parte pa ON pa.id=l.parte_id WHERE pa.estado='APROBADO' AND pa.anio=? AND pa.mes<=?");if(product!=null)sql.append(" AND pr.id=?");if(center!=null)sql.append(" AND pa.centro_id=?");sql.append(" GROUP BY pr.id,pr.nombre,pr.unidad ORDER BY pr.nombre");return run(sql.toString(),year,month,product,center);
    }
    public List<Map<String,Object>> water(int year,int month,Long center)throws SQLException{
        StringBuilder sql=new StringBuilder("SELECT ce.nombre AS element,'m³' AS unit");for(int m=1;m<=month;m++)sql.append(",sum(pa.agua_m3) FILTER (WHERE pa.mes=").append(m).append(") AS m").append(m);sql.append(",sum(pa.agua_m3) AS total FROM centro ce JOIN parte pa ON pa.centro_id=ce.id WHERE pa.estado='APROBADO' AND pa.anio=? AND pa.mes<=?");if(center!=null)sql.append(" AND ce.id=?");sql.append(" GROUP BY ce.id,ce.nombre ORDER BY ce.nombre");return run(sql.toString(),year,month,center,null);
    }
    private List<Map<String,Object>> run(String sql,int year,int month,Long first,Long second)throws SQLException{try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement(sql)){int i=1;p.setInt(i++,year);p.setInt(i++,month);if(first!=null)p.setLong(i++,first);if(second!=null)p.setLong(i,second);try(ResultSet r=p.executeQuery()){List<Map<String,Object>> rows=new ArrayList<>();ResultSetMetaData meta=r.getMetaData();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();for(int col=1;col<=meta.getColumnCount();col++)row.put(meta.getColumnLabel(col),r.getObject(col));rows.add(row);}return rows;}}}
}
