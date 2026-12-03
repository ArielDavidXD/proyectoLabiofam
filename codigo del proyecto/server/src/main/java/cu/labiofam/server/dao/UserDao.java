package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import cu.labiofam.server.security.PasswordHasher;
import java.sql.*;
import java.util.*;

/** Operaciones de persistencia de cuentas de usuario. */
public final class UserDao {
    public List<Map<String,Object>> list() throws SQLException {
        String sql="SELECT u.id,u.nombre_completo,u.usuario,u.rol,u.centro_id,c.nombre AS centro,u.activo FROM usuario u LEFT JOIN centro c ON c.id=u.centro_id ORDER BY u.nombre_completo";
        List<Map<String,Object>> rows=new ArrayList<>();
        try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){
            while(r.next()){Map<String,Object> row=new LinkedHashMap<>();row.put("id",r.getLong("id"));row.put("fullName",r.getString("nombre_completo"));row.put("username",r.getString("usuario"));row.put("role",r.getString("rol"));row.put("centerId",r.getObject("centro_id"));row.put("center",r.getString("centro"));row.put("active",r.getBoolean("activo"));rows.add(row);}
        } return rows;
    }
    public List<Map<String,Object>> centers() throws SQLException {
        List<Map<String,Object>> rows=new ArrayList<>();
        try(Connection c=Database.connect();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT id,nombre FROM centro WHERE activo=true ORDER BY nombre")){while(r.next())rows.add(Map.of("id",r.getLong(1),"name",r.getString(2)));}
        return rows;
    }
    public boolean activeCenterExists(long centerId) throws SQLException {
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement("SELECT 1 FROM centro WHERE id=? AND activo=true")){p.setLong(1,centerId);try(ResultSet r=p.executeQuery()){return r.next();}}
    }
    public void create(String name,String username,String password,String role,Long centerId) throws SQLException {
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement("INSERT INTO usuario(nombre_completo,usuario,contrasena_hash,rol,centro_id,activo) VALUES (?,?,?,?,?,true)")){
            p.setString(1,name);p.setString(2,username);p.setString(3,PasswordHasher.hash(password));p.setString(4,role);if(centerId==null)p.setNull(5,Types.BIGINT);else p.setLong(5,centerId);p.executeUpdate();
        }
    }
    public void update(long id,String name,String role,Long centerId) throws SQLException {
        try(Connection c=Database.connect()){
            c.setAutoCommit(false);
            try{
                String currentRole=null;boolean active=false;
                try(PreparedStatement lock=c.prepareStatement("SELECT rol,activo FROM usuario WHERE id=? FOR UPDATE")){
                    lock.setLong(1,id);
                    try(ResultSet r=lock.executeQuery()){
                        if(!r.next())throw new IllegalArgumentException("No se encontró el usuario.");
                        currentRole=r.getString(1);active=r.getBoolean(2);
                    }
                }
                if(active&&"ADMINISTRADOR".equals(currentRole)&&!"ADMINISTRADOR".equals(role)){
                    try(Statement tableLock=c.createStatement()){tableLock.execute("LOCK TABLE usuario IN EXCLUSIVE MODE");}
                    try(Statement count=c.createStatement();ResultSet admins=count.executeQuery("SELECT count(*) FROM usuario WHERE rol='ADMINISTRADOR' AND activo=true")){
                        admins.next();
                        if(admins.getInt(1)<=1)throw new IllegalArgumentException("Debe permanecer al menos un Administrador activo.");
                    }
                }
                try(PreparedStatement p=c.prepareStatement("UPDATE usuario SET nombre_completo=?,rol=?,centro_id=? WHERE id=?")){
                    p.setString(1,name);p.setString(2,role);if(centerId==null)p.setNull(3,Types.BIGINT);else p.setLong(3,centerId);p.setLong(4,id);p.executeUpdate();
                }
                c.commit();
            }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
        }
    }
    public void resetPassword(long id,String password) throws SQLException {
        try(Connection c=Database.connect();PreparedStatement p=c.prepareStatement("UPDATE usuario SET contrasena_hash=? WHERE id=?")){p.setString(1,PasswordHasher.hash(password));p.setLong(2,id);if(p.executeUpdate()==0)throw new IllegalArgumentException("No se encontró el usuario.");}
    }
    public void setActive(long id,boolean active) throws SQLException {
        try(Connection c=Database.connect()){
            c.setAutoCommit(false);
            try(PreparedStatement lock=c.prepareStatement("SELECT rol,activo FROM usuario WHERE id=? FOR UPDATE")){
                lock.setLong(1,id);try(ResultSet r=lock.executeQuery()){
                    if(!r.next())throw new IllegalArgumentException("No se encontró el usuario.");
                    if(!active&&"ADMINISTRADOR".equals(r.getString(1))&&r.getBoolean(2)){
                        try(Statement tableLock=c.createStatement()){tableLock.execute("LOCK TABLE usuario IN EXCLUSIVE MODE");}
                        try(Statement count=c.createStatement();ResultSet admins=count.executeQuery("SELECT count(*) FROM usuario WHERE rol='ADMINISTRADOR' AND activo=true")){admins.next();if(admins.getInt(1)<=1)throw new IllegalArgumentException("Debe permanecer al menos un Administrador activo.");}
                    }
                }
                try(PreparedStatement update=c.prepareStatement("UPDATE usuario SET activo=? WHERE id=?")){update.setBoolean(1,active);update.setLong(2,id);update.executeUpdate();}
                c.commit();
            }catch(SQLException|RuntimeException ex){c.rollback();throw ex;}
        }
    }
}
