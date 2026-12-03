package cu.labiofam.client.controller;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.model.Notificacion;
import java.util.List;
import java.util.Map;

/** Coordina la consulta y apertura de notificaciones del directivo. */
public final class NotificacionController {
    private final ApiClient api;

    public NotificacionController() { this(ApiClient.getInstance()); }
    NotificacionController(ApiClient api) { this.api = api; }

    public List<Notificacion> listar(String filter) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.getList("/api/notifications?filter=" + filter, Notificacion.class);
    }

    public Notificacion abrir(long id) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.get("/api/notifications/" + id, Notificacion.class);
    }
}
