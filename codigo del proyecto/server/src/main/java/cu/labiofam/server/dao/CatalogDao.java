package cu.labiofam.server.dao;

import cu.labiofam.server.db.Database;
import cu.labiofam.shared.enums.ProductiveUnitType;
import cu.labiofam.shared.validation.TextRules;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** Consultas JDBC del catálogo. Los tipos se validan antes de llegar a este DAO. */
public class CatalogDao {
    public List<Map<String, Object>> list(String kind) throws SQLException {
        String sql = switch (kind) {
            case "centros" -> "SELECT c.id,c.nombre,c.tipo_unidad_productiva,c.activo FROM centro c ORDER BY c.nombre";
            case "productos" -> "SELECT p.id,p.nombre,p.unidad,p.precio,p.origen,p.activo,EXISTS(SELECT 1 FROM linea_produccion l WHERE l.producto_id=p.id) AS tiene_partes FROM producto p ORDER BY p.nombre";
            default -> throw new IllegalArgumentException("Tipo de catálogo inválido.");
        };
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection connection = Database.connect(); Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            ResultSetMetaData metadata = rows.getMetaData();
            while (rows.next()) {
                Map<String, Object> item = new LinkedHashMap<>();
                for (int column = 1; column <= metadata.getColumnCount(); column++) item.put(metadata.getColumnLabel(column), rows.getObject(column));
                result.add(item);
            }
            if (kind.equals("centros")) for (Map<String, Object> item : result) item.put("producto_ids", productIds(connection, ((Number)item.get("id")).longValue()));
            return result;
        }
    }

    public void create(String kind, Map<?, ?> input) throws SQLException {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                save(connection, kind, null, input);
                connection.commit();
            } catch (SQLException | RuntimeException ex) { connection.rollback(); throw ex; }
        }
    }

    public void update(String kind, long id, Map<?, ?> input) throws SQLException {
        try (Connection connection = Database.connect()) {
            connection.setAutoCommit(false);
            try {
                save(connection, kind, id, input);
                connection.commit();
            } catch (SQLException | RuntimeException ex) { connection.rollback(); throw ex; }
        }
    }

    private void save(Connection c, String kind, Long id, Map<?, ?> input) throws SQLException {
        String name = TextRules.normalizeSpaces(string(input, "nombre"));
        switch (kind) {
            case "productos" -> saveProduct(c, id, input, name);
            case "centros" -> saveCenter(c, id, input, name);
            default -> throw new IllegalArgumentException("Tipo de catálogo inválido.");
        }
    }

    private void saveProduct(Connection c, Long id, Map<?, ?> input, String name) throws SQLException {
        String unit = string(input, "unidad"), origin = string(input, "origen");
        BigDecimal price = new BigDecimal(string(input, "precio"));
        if (id != null && exists(c, "SELECT 1 FROM linea_produccion WHERE producto_id=? LIMIT 1", id)) {
            try (PreparedStatement p = c.prepareStatement("SELECT unidad FROM producto WHERE id=? FOR UPDATE")) {
                p.setLong(1, id); try (ResultSet r = p.executeQuery()) { if (r.next() && !r.getString(1).equals(unit)) throw new IllegalArgumentException("La unidad no se puede cambiar porque el producto ya tiene partes registrados."); }
            }
        }
        if (id == null) execute(c, "INSERT INTO producto(nombre,unidad,precio,origen) VALUES (?,?,?,?)", name, unit, price, origin);
        else execute(c, "UPDATE producto SET nombre=?,unidad=?,precio=?,origen=? WHERE id=?", name, unit, price, origin, id);
    }

    private void saveCenter(Connection c, Long id, Map<?, ?> input, String name) throws SQLException {
        String unitType = string(input, "tipo_unidad_productiva");
        if (ProductiveUnitType.fromCode(unitType) == null) throw new IllegalArgumentException("Seleccione un tipo de unidad productiva válido.");
        if (id == null) execute(c, "INSERT INTO centro(nombre,tipo_unidad_productiva) VALUES (?,?)", name, unitType);
        else execute(c, "UPDATE centro SET nombre=?,tipo_unidad_productiva=? WHERE id=?", name, unitType, id);
        long centerId = id == null ? lastId(c, "centro") : id;
        // Se conservan los productos ya asignados aunque estén inactivos; solo se
        // exige que estén activos cuando se asignan por primera vez.
        Set<Long> previouslyAssigned = new HashSet<>(productIds(c, centerId));
        try (PreparedStatement delete = c.prepareStatement("DELETE FROM centro_producto WHERE centro_id=?")) { delete.setLong(1, centerId); delete.executeUpdate(); }
        Object ids = input.get("producto_ids");
        if (ids instanceof List<?> productIds) for (Object productId : productIds) {
            long value = Long.parseLong(productId.toString());
            if (!previouslyAssigned.contains(value) && !exists(c, "SELECT 1 FROM producto WHERE id=? AND activo=true", value)) {
                throw new IllegalArgumentException("Solo se pueden asignar productos activos.");
            }
            execute(c, "INSERT INTO centro_producto(centro_id,producto_id) VALUES (?,?)", centerId, value);
        }
    }

    public void setActive(String kind, long id, boolean active) throws SQLException {
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                if (!active && kind.equals("centros") && exists(c, "SELECT 1 FROM parte WHERE centro_id=? AND estado='ENVIADO' LIMIT 1", id)) throw new IllegalArgumentException("No se puede desactivar el centro porque tiene partes enviados pendientes de revisión.");
                String table = table(kind);
                execute(c, "UPDATE " + table + " SET activo=? WHERE id=?", active, id);
                c.commit();
            } catch (SQLException | RuntimeException ex) { c.rollback(); throw ex; }
        }
    }

    private List<Long> productIds(Connection c, long centerId) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement p = c.prepareStatement("SELECT producto_id FROM centro_producto WHERE centro_id=? ORDER BY producto_id")) { p.setLong(1, centerId); try (ResultSet r = p.executeQuery()) { while (r.next()) ids.add(r.getLong(1)); } }
        return ids;
    }
    private boolean exists(Connection c, String sql, long id) throws SQLException { try (PreparedStatement p=c.prepareStatement(sql)) { p.setLong(1,id); try(ResultSet r=p.executeQuery()){return r.next();} } }
    private long lastId(Connection c, String table) throws SQLException { try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT currval(pg_get_serial_sequence('"+table+"','id'))")){r.next();return r.getLong(1);} }
    private String table(String kind) { return switch(kind) { case "centros" -> "centro"; case "productos" -> "producto"; default -> throw new IllegalArgumentException("Tipo de catálogo inválido."); }; }
    private String string(Map<?,?> input, String key) { Object value=input.get(key); return value==null ? "" : value.toString().trim(); }
    private long number(Map<?,?> input,String key) { return Long.parseLong(string(input,key)); }
    private void execute(Connection c,String sql,Object... values) throws SQLException { try(PreparedStatement p=c.prepareStatement(sql)){for(int i=0;i<values.length;i++)p.setObject(i+1,values[i]);p.executeUpdate();} }
}
