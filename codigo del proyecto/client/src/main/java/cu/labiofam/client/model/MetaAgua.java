package cu.labiofam.client.model;

import java.math.BigDecimal;
import java.util.Map;

public record MetaAgua(long id, String tipoUnidadProductiva, String element, String unit,
                       int year, BigDecimal target) {
    public static MetaAgua fromApi(Map<String, Object> data) {
        return new MetaAgua(((Number) data.get("id")).longValue(), text(data.get("tipo_unidad_productiva")),
            text(data.get("element")), text(data.get("unidad")), ((Number) data.get("year")).intValue(),
            data.get("target") == null ? null : new BigDecimal(data.get("target").toString()));
    }
    private static String text(Object value) { return value == null ? null : value.toString(); }
}
