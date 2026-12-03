package cu.labiofam.client.controller;

import cu.labiofam.client.model.LineaParteFormulario;
import cu.labiofam.client.model.ParteFormulario;
import cu.labiofam.client.service.ApiClient;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordina las operaciones del responsable sobre sus partes mensuales. */
public final class ParteController {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");
    private final ApiClient api;

    public ParteController() { this(ApiClient.getInstance()); }
    ParteController(ApiClient api) { this.api = api; }

    public List<Map<String, Object>> listar(int year) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.getList("/api/parts?year=" + year);
    }

    public List<Map<String, Object>> solicitudesPendientes() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.getList("/api/parts/pending-requests");
    }

    public Map<String, Object> obtener(long id) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.get("/api/parts/" + id);
    }

    public List<Map<String, Object>> productosDelCentro() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.getList("/api/parts/products");
    }

    /** Devuelve el primer error de captura; la vista decide cómo presentarlo. */
    public String validarParte(boolean monthSelected, boolean submit, String waterText,
                               List<LineaParteFormulario> lines, String observations) {
        if (!monthSelected) return "Seleccione el mes.";
        String water = waterText == null ? "" : waterText.trim();
        if (water.isEmpty()) {
            if (submit) return "Escriba el agua consumida. Si no hubo consumo, escriba 0.";
        } else {
            try {
                BigDecimal amount = new BigDecimal(water.replace(',', '.'));
                if (amount.signum() < 0) return "El agua consumida debe ser un número mayor o igual que cero.";
                if (amount.scale() > 2) return "El agua consumida admite hasta 2 decimales.";
                if (amount.compareTo(MAX_AMOUNT) > 0) return "El agua consumida no puede superar 999 999 999,99.";
            } catch (NumberFormatException ex) {
                return "El agua consumida debe ser un número mayor o igual que cero.";
            }
        }
        for (LineaParteFormulario line : lines) {
            String quantity = line.quantity() == null ? "" : line.quantity().trim();
            String product = line.productName();
            if (quantity.isEmpty()) {
                if (submit) return "Complete la cantidad de " + product + ". Si no hubo producción, escriba 0.";
            } else {
                try {
                    BigDecimal amount = new BigDecimal(quantity.replace(',', '.'));
                    if (amount.signum() < 0) return "La cantidad de " + product + " debe ser mayor o igual que cero.";
                    if (amount.scale() > 2) return "La cantidad de " + product + " admite hasta 2 decimales.";
                    if (amount.compareTo(MAX_AMOUNT) > 0) return "La cantidad de " + product + " no puede superar 999 999 999,99.";
                } catch (NumberFormatException ex) {
                    return "La cantidad de " + product + " debe ser un número válido.";
                }
            }
        }
        if (observations != null && observations.length() > 300) {
            return "Las observaciones no pueden superar 300 caracteres.";
        }
        return null;
    }

    public boolean existeParteEnPeriodo(int year, int month) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<Map<String, Object>> parts = listar(year);
        if (parts == null) return false;
        return parts.stream().anyMatch(part -> part.get("month") instanceof Number n && n.intValue() == month);
    }

    public void guardar(ParteFormulario form, boolean submit) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> body = new HashMap<>();
        body.put("year", form.year());
        body.put("month", form.month());
        if (form.partId() != null) {
            body.put("partId", form.partId());
            body.put("version", form.version());
        }
        body.put("waterM3", form.waterM3());
        body.put("observations", form.observations());
        List<Map<String, Object>> lines = new ArrayList<>();
        for (LineaParteFormulario line : form.lines()) {
            Map<String, Object> row = new HashMap<>();
            row.put("productId", line.productId());
            row.put("quantity", line.quantity());
            lines.add(row);
        }
        body.put("lines", lines);
        api.post(submit ? "/api/parts/send" : "/api/parts/draft", body);
    }

    public void eliminarBorrador(long partId, long version) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        api.delete("/api/parts/" + partId + "?version=" + version);
    }
}
