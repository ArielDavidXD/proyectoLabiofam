package cu.labiofam.client.controller;

import cu.labiofam.client.service.ApiClient;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordina recepción, seguimiento y revisión de partes en el especialista. */
public final class RevisionController {
    private final ApiClient api;

    public RevisionController() { this(ApiClient.getInstance()); }
    RevisionController(ApiClient api) { this.api = api; }

    public List<Map<String, Object>> listarPartes(int year, Integer month, Long centerId, String state)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        StringBuilder path = new StringBuilder("/api/review/parts?year=").append(year);
        if (month != null) path.append("&month=").append(month);
        if (centerId != null) path.append("&centerId=").append(centerId);
        path.append("&state=").append(state == null ? "TODOS" : state);
        return api.getList(path.toString());
    }

    public List<Map<String, Object>> seguimiento(int year, int month)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.getList("/api/review/follow-up?year=" + year + "&month=" + month);
    }

    public Map<String, Object> obtenerParte(long id) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.get("/api/review/parts/" + id);
    }

    public Map<String, Object> aprobar(long id) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.post("/api/review/parts/" + id + "/aprobar", Map.of());
    }

    public void cambiarEstado(long id, boolean reabrir, String comment)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        String action = reabrir ? "REABRIR" : "DEVOLVER";
        api.post("/api/review/parts/" + id + "/" + action, Map.of("comment", comment));
    }

    public String validarComentario(String comment) {
        String value = comment == null ? "" : comment.trim();
        if (value.length() < 5) return "Escriba un comentario de al menos 5 caracteres para el centro.";
        if (value.length() > 300) return "El comentario no puede superar 300 caracteres.";
        return null;
    }

    public void reclamar(long centerId, int year, int month)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> body = new HashMap<>();
        body.put("centerId", centerId);
        body.put("year", year);
        body.put("month", month);
        api.post("/api/review/requests", body);
    }
}
