package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import java.sql.*;
import java.util.*;

/** Lectura y marcado compartido de notificaciones para los directivos. */
public final class NotificationDao {
    public List<Map<String,Object>> list(String filter)throws SQLException{
        String where = "TODAS".equalsIgnoreCase(filter) ? "" :
                       ("LEIDAS".equalsIgnoreCase(filter) ? " WHERE leida=true" : " WHERE leida=false");
        try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id,tipo,elemento,anio,mes,real_acumulado,meta,cumplimiento,fecha,leida FROM notificacion"+where+" ORDER BY fecha DESC,id DESC")){
            List<Map<String,Object>> result=new ArrayList<>();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("id",r.getLong("id"));row.put("type",r.getString("tipo"));row.put("element",r.getString("elemento"));row.put("year",r.getInt("anio"));row.put("month",r.getInt("mes"));row.put("actual",r.getBigDecimal("real_acumulado"));row.put("target",r.getBigDecimal("meta"));row.put("compliance",r.getBigDecimal("cumplimiento"));row.put("date",r.getTimestamp("fecha"));row.put("read",r.getBoolean("leida"));result.add(row);}return result;
        }
    }
    public Map<String,Object> markReadAndGet(long id)throws SQLException{
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement("UPDATE notificacion SET leida=true WHERE id=? RETURNING id,tipo,elemento,anio,mes,real_acumulado,meta,cumplimiento,fecha,leida")){p.setLong(1,id);try(ResultSet r=p.executeQuery()){if(!r.next())return null;Map<String,Object> row=new LinkedHashMap<>();row.put("id",r.getLong("id"));row.put("type",r.getString("tipo"));row.put("element",r.getString("elemento"));row.put("year",r.getInt("anio"));row.put("month",r.getInt("mes"));row.put("actual",r.getBigDecimal("real_acumulado"));row.put("target",r.getBigDecimal("meta"));row.put("compliance",r.getBigDecimal("cumplimiento"));row.put("date",r.getTimestamp("fecha"));row.put("read",r.getBoolean("leida"));return row;}}
    }
}
