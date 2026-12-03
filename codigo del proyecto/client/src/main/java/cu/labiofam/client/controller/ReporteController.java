package cu.labiofam.client.controller;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.model.FilaComparacion;
import cu.labiofam.client.model.FilaReporte;
import cu.labiofam.client.model.FiltrosReporte;
import cu.labiofam.client.model.OpcionFiltro;
import cu.labiofam.client.model.Reporte;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Coordina la carga de filtros y generación de reportes estadísticos. */
public final class ReporteController {
    private final ApiClient api;

    public ReporteController() { this(ApiClient.getInstance()); }
    ReporteController(ApiClient api) { this.api = api; }

    public FiltrosReporte filtros() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> response = api.get("/api/reports/filters");
        return new FiltrosReporte(opciones(response.get("products")), opciones(response.get("centers")));
    }

    public Reporte generar(String type, int year, int month, Long productId, Long centerId)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        StringBuilder path = new StringBuilder("/api/reports?type=").append(type)
            .append("&year=").append(year).append("&month=").append(month);
        if (productId != null) path.append("&productId=").append(productId);
        if (centerId != null) path.append("&centerId=").append(centerId);
        Map<String, Object> response = api.get(path.toString());
        if ("R-03".equals(type)) {
            return new Reporte(type, year, month, List.of(), comparaciones(response.get("production")),
                comparaciones(response.get("water")));
        }
        return new Reporte(type, year, month, filas(response.get("rows"), month), List.of(), List.of());
    }

    private List<OpcionFiltro> opciones(Object value) {
        List<OpcionFiltro> result = new ArrayList<>();
        if (value instanceof List<?> rows) for (Object item : rows) {
            if (item instanceof Map<?, ?> row) {
                Object id = row.get("id");
                result.add(new OpcionFiltro(id instanceof Number n ? n.longValue() : null,
                    row.get("name") == null ? "" : row.get("name").toString()));
            }
        }
        return result;
    }

    private List<FilaReporte> filas(Object value, int month) {
        List<FilaReporte> result = new ArrayList<>();
        if (value instanceof List<?> rows) for (Object item : rows)
            if (item instanceof Map<?, ?> row) result.add(FilaReporte.fromApi(stringMap(row), month));
        return result;
    }

    private List<FilaComparacion> comparaciones(Object value) {
        List<FilaComparacion> result = new ArrayList<>();
        if (value instanceof List<?> rows) for (Object item : rows)
            if (item instanceof Map<?, ?> row) result.add(FilaComparacion.fromApi(stringMap(row)));
        return result;
    }

    private Map<String, Object> stringMap(Map<?, ?> source) {
        Map<String, Object> result = new java.util.HashMap<>();
        source.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }
}
