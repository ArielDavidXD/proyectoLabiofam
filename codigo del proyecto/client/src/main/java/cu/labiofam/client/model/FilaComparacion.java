package cu.labiofam.client.model;

import java.math.BigDecimal;
import java.util.Map;

/** Resultado de una comparación real frente a meta. */
public record FilaComparacion(String elementId, String element, String unit, BigDecimal actual,
                              boolean hasData, BigDecimal annualTarget, BigDecimal periodTarget,
                              BigDecimal deviation, BigDecimal compliance, String state) {
    public static FilaComparacion fromApi(Map<String, Object> data) {
        return new FilaComparacion(text(data.get("elementId")), text(data.get("element")), text(data.get("unit")),
            decimal(data.get("actual")), Boolean.parseBoolean(String.valueOf(data.get("hasData"))),
            decimal(data.get("annualTarget")), decimal(data.get("periodTarget")), decimal(data.get("deviation")),
            decimal(data.get("compliance")), text(data.get("state")));
    }
    private static String text(Object value) { return value == null ? null : value.toString(); }
    private static BigDecimal decimal(Object value) { return value == null ? null : new BigDecimal(value.toString()); }
}
