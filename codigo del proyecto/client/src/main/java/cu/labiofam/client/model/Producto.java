package cu.labiofam.client.model;

import java.math.BigDecimal;
import java.util.Map;

/** Bioproducto representado en las respuestas de catálogo. */
public record Producto(long id, String nombre, String unidad, BigDecimal precio,
                       String origen, boolean activo, boolean tienePartes) {
    public static Producto fromApi(Map<String, Object> data) {
        return new Producto(number(data.get("id")), text(data.get("nombre")), text(data.get("unidad")),
            decimal(data.get("precio")), text(data.get("origen")), bool(data.get("activo")),
            bool(data.get("tiene_partes")));
    }

    private static long number(Object value) { return ((Number) value).longValue(); }
    private static String text(Object value) { return value == null ? null : value.toString(); }
    private static BigDecimal decimal(Object value) { return value == null ? null : new BigDecimal(value.toString()); }
    private static boolean bool(Object value) { return Boolean.parseBoolean(String.valueOf(value)); }
}
