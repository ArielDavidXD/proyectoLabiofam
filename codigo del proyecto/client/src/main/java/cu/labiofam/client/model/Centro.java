package cu.labiofam.client.model;

import java.util.Map;

/** Modelo mínimo de centro usado en el formulario de usuarios. */
public record Centro(long id, String nombre) {
    public static Centro fromApi(Map<String, Object> data) {
        Object rawId = data.get("id");
        long id = rawId instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(rawId));
        Object rawName = data.get("name");
        return new Centro(id, rawName == null ? "" : rawName.toString());
    }

    @Override
    public String toString() {
        return nombre;
    }
}
