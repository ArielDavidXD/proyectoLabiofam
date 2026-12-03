package cu.labiofam.client.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Fila de producción o consumo de agua con sus valores mensuales. */
public record FilaReporte(String element, String unit, List<BigDecimal> monthlyValues, BigDecimal total) {
    public FilaReporte {
        monthlyValues = Collections.unmodifiableList(new ArrayList<>(monthlyValues));
    }

    public static FilaReporte fromApi(Map<String, Object> data, int monthCount) {
        List<BigDecimal> monthly = new ArrayList<>();
        for (int month = 1; month <= monthCount; month++) monthly.add(decimal(data.get("m" + month)));
        return new FilaReporte(text(data.get("element")), text(data.get("unit")), monthly, decimal(data.get("total")));
    }

    private static String text(Object value) { return value == null ? null : value.toString(); }
    private static BigDecimal decimal(Object value) { return value == null ? null : new BigDecimal(value.toString()); }
}
