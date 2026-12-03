package cu.labiofam.server.service;

import cu.labiofam.server.dao.CatalogDao;
import cu.labiofam.shared.enums.ProductiveUnitType;
import cu.labiofam.shared.validation.TextRules;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Valida las reglas de entrada antes de delegar la persistencia del catálogo. */
public class CatalogService {
    private static final Set<String> UNITS = Set.of("t", "kg", "L", "millones", "unidades");
    private static final Set<String> ORIGINS = Set.of("Producción local", "Otra provincia");
    private final CatalogDao dao;
    public CatalogService(CatalogDao dao) { this.dao = dao; }

    public List<Map<String, Object>> list(String kind) throws Exception { return dao.list(kind); }
    public void create(String kind, Map<?, ?> data) throws Exception { validate(kind, data); dao.create(kind, data); }
    public void update(String kind, long id, Map<?, ?> data) throws Exception { validate(kind, data); dao.update(kind, id, data); }
    public void setActive(String kind, long id, boolean active) throws Exception { dao.setActive(kind, id, active); }

    private void validate(String kind, Map<?, ?> data) {
        if (!Set.of("centros", "productos").contains(kind)) throw new IllegalArgumentException("Tipo de catálogo inválido.");
        Object nameValue = data.get("nombre");
        String name = TextRules.normalizeSpaces(nameValue == null ? "" : nameValue.toString());
        if (name.length() < 3 || name.length() > 60) throw new IllegalArgumentException("El nombre debe tener entre 3 y 60 caracteres.");
        if (!TextRules.hasLetter(name)) throw new IllegalArgumentException("El nombre debe contener al menos una letra.");
        if (kind.equals("productos")) {
            String unit = text(data, "unidad"), origin = text(data, "origen");
            if (!UNITS.contains(unit)) throw new IllegalArgumentException("Seleccione una unidad válida.");
            if (!ORIGINS.contains(origin)) throw new IllegalArgumentException("Seleccione un origen válido.");
            BigDecimal price;
            try { price = new BigDecimal(text(data, "precio")); }
            catch (NumberFormatException ex) { throw new IllegalArgumentException("El precio unitario debe ser un número mayor que cero."); }
            if (price.signum() <= 0) throw new IllegalArgumentException("El precio unitario debe ser un número mayor que cero.");
            if (price.scale() > 4) throw new IllegalArgumentException("El precio unitario admite hasta 4 decimales.");
            if (price.compareTo(new BigDecimal("999999.9999")) > 0) throw new IllegalArgumentException("El precio unitario no puede superar 999 999,9999.");
        }
        if (kind.equals("centros")) {
            if (ProductiveUnitType.fromCode(text(data, "tipo_unidad_productiva")) == null) throw new IllegalArgumentException("Seleccione un tipo de unidad productiva.");
            Object ids = data.get("producto_ids");
            if (!(ids instanceof List<?> list)) throw new IllegalArgumentException("La selección de productos no es válida.");
            if (list.isEmpty()) throw new IllegalArgumentException("Seleccione al menos un producto que fabrique el centro.");
        }
    }
    private String text(Map<?, ?> data, String key) { Object value=data.get(key); return value == null ? "" : value.toString().trim(); }
}
