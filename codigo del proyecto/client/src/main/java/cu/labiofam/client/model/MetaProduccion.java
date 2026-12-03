package cu.labiofam.client.model;

import java.math.BigDecimal;
import java.util.Map;

public record MetaProduccion(long id, Long productId, String product, String unit, int year,
                             BigDecimal target, String destination, BigDecimal value) {
    public static MetaProduccion fromApi(Map<String, Object> data) {
        return new MetaProduccion(number(data.get("id")), nullableNumber(data.get("element_id")),
            text(data.get("element")), text(data.get("unidad")), ((Number) data.get("year")).intValue(),
            decimal(data.get("target")), text(data.get("destination")), decimal(data.get("value")));
    }
    private static long number(Object value) { return ((Number) value).longValue(); }
    private static Long nullableNumber(Object value) { return value instanceof Number n ? n.longValue() : null; }
    private static String text(Object value) { return value == null ? null : value.toString(); }
    private static BigDecimal decimal(Object value) { return value == null ? null : new BigDecimal(value.toString()); }
}
