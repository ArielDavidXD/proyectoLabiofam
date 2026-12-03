package cu.labiofam.client.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Centro productivo representado en las respuestas de catálogo. */
public record CentroCatalogo(long id, String nombre, String tipoUnidadProductiva,
                             boolean activo, List<Long> productoIds) {
    public CentroCatalogo { productoIds = List.copyOf(productoIds); }

    public static CentroCatalogo fromApi(Map<String, Object> data) {
        List<Long> ids = new ArrayList<>();
        Object products = data.get("producto_ids");
        if (products instanceof List<?> values) {
            for (Object value : values) if (value instanceof Number number) ids.add(number.longValue());
        }
        Object rawId = data.get("id");
        return new CentroCatalogo(((Number) rawId).longValue(), text(data.get("nombre")),
            text(data.get("tipo_unidad_productiva")), Boolean.parseBoolean(String.valueOf(data.get("activo"))), ids);
    }

    private static String text(Object value) { return value == null ? null : value.toString(); }
}
