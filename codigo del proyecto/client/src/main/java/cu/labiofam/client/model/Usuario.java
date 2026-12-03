package cu.labiofam.client.model;

import java.util.Map;

/** Modelo de lectura de un usuario recibido desde la API. */
public record Usuario(
    long id,
    String nombreCompleto,
    String nombreUsuario,
    String rol,
    Long centroId,
    String centro,
    boolean activo
) {
    public static Usuario fromApi(Map<String, Object> data) {
        return new Usuario(
            number(data.get("id")),
            string(data.get("fullName")),
            string(data.get("username")),
            string(data.get("role")),
            nullableNumber(data.get("centerId")),
            string(data.get("center")),
            Boolean.parseBoolean(String.valueOf(data.get("active")))
        );
    }

    public String rolVisible() {
        return switch (rol == null ? "" : rol) {
            case "RESPONSABLE_CENTRO" -> "Responsable de centro";
            case "ESPECIALISTA_PRODUCCION" -> "Especialista de producción";
            case "DIRECTIVO" -> "Directivo";
            case "ADMINISTRADOR" -> "Administrador";
            default -> rol;
        };
    }

    private static String string(Object value) {
        return value == null ? null : value.toString();
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static Long nullableNumber(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
