package cu.labiofam.client.controller;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.model.MetaAguaFormulario;
import cu.labiofam.client.model.MetaProduccionFormulario;
import cu.labiofam.client.model.MetaAgua;
import cu.labiofam.client.model.MetaProduccion;
import cu.labiofam.client.model.FilaComparacion;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordina metas del plan y consultas de comparación. */
public final class PlanController {
    private static final BigDecimal MAX_TARGET = new BigDecimal("999999999.99");
    private final ApiClient api;

    public PlanController() { this(ApiClient.getInstance()); }
    PlanController(ApiClient api) { this.api = api; }

    public List<MetaProduccion> metasProduccion(int year) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<MetaProduccion> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList("/api/targets/production?year=" + year);
        if (rows != null) for (Map<String, Object> row : rows) result.add(MetaProduccion.fromApi(row));
        return result;
    }

    public List<MetaAgua> metasAgua(int year) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<MetaAgua> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList("/api/targets/water?year=" + year);
        if (rows != null) for (Map<String, Object> row : rows) result.add(MetaAgua.fromApi(row));
        return result;
    }

    private void guardarMetaProduccion(Long id, Map<String, Object> data) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        if (id == null) api.post("/api/targets/production", data);
        else api.put("/api/targets/production/" + id, data);
    }

    public Map<String, String> validarMetaAgua(MetaAguaFormulario form) {
        Map<String, String> errors = new HashMap<>();
        String text = form.metaAnual() == null ? "" : form.metaAnual().trim();
        if (form.tipoUnidadProductiva() == null) errors.put("tipo", "Seleccione el tipo de unidad productiva.");
        if (text.isEmpty()) errors.put("meta", "Escriba la meta anual de agua.");
        else {
            try {
                BigDecimal value = new BigDecimal(text.replace(',', '.'));
                if (value.signum() <= 0) errors.put("meta", "La meta debe ser un número mayor que cero.");
                else if (value.scale() > 2) errors.put("meta", "La meta admite hasta 2 decimales.");
                else if (value.compareTo(MAX_TARGET) > 0) errors.put("meta", "La meta no puede superar 999 999 999,99.");
            } catch (NumberFormatException ex) {
                errors.put("meta", "La meta debe ser un número mayor que cero.");
            }
        }
        return errors;
    }

    public void guardarMetaAgua(Long id, MetaAguaFormulario form) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> data = new HashMap<>();
        data.put("tipo_unidad_productiva", form.tipoUnidadProductiva());
        data.put("year", form.year());
        data.put("target", new BigDecimal(form.metaAnual().trim().replace(',', '.')).toPlainString());
        guardarMetaAgua(id, data);
    }

    public Map<String, String> validarMetaProduccion(MetaProduccionFormulario form) {
        Map<String, String> errors = new HashMap<>();
        String text = form.meta() == null ? "" : form.meta().trim();
        if (text.isEmpty()) errors.put("meta", "Escriba la meta de cantidad.");
        else {
            try {
                BigDecimal value = new BigDecimal(text.replace(',', '.'));
                if (value.signum() <= 0) errors.put("meta", "La meta debe ser un número mayor que cero.");
                else if (value.scale() > 2) errors.put("meta", "La meta admite hasta 2 decimales.");
                else if (value.compareTo(MAX_TARGET) > 0) errors.put("meta", "La meta no puede superar 999 999 999,99.");
            } catch (NumberFormatException ex) {
                errors.put("meta", "La meta debe ser un número mayor que cero.");
            }
        }
        return errors;
    }

    public void guardarMetaProduccion(Long id, MetaProduccionFormulario form)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> data = new HashMap<>();
        data.put("elementId", form.productId());
        data.put("year", form.year());
        data.put("target", new BigDecimal(form.meta().trim().replace(',', '.')).toPlainString());
        data.put("destination", form.destino());
        guardarMetaProduccion(id, data);
    }

    private void guardarMetaAgua(Long id, Map<String, Object> data) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        if (id == null) api.post("/api/targets/water", data);
        else api.put("/api/targets/water/" + id, data);
    }

    public void eliminarMetaProduccion(long id) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        api.delete("/api/targets/production/" + id);
    }

    public void eliminarMetaAgua(long id) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        api.delete("/api/targets/water/" + id);
    }

    public boolean existeMetaAgua(int year, String unitType) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<MetaAgua> existing = metasAgua(year);
        return existing != null && existing.stream()
            .anyMatch(row -> unitType.equals(row.tipoUnidadProductiva()));
    }

    public boolean existeMetaProduccion(int year, long productId) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<MetaProduccion> existing = metasProduccion(year);
        return existing != null && existing.stream()
            .anyMatch(row -> row.productId() != null && row.productId() == productId);
    }

    public List<FilaComparacion> comparar(String kind, int year, int month, String elementId)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        String endpoint = "/api/comparisons?kind=" + kind + "&year=" + year + "&month=" + month
            + "&elementId=" + (elementId == null ? "all" : elementId);
        List<FilaComparacion> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList(endpoint);
        if (rows != null) for (Map<String, Object> row : rows) result.add(FilaComparacion.fromApi(row));
        return result;
    }
}
