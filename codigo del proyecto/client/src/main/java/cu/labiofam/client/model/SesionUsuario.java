package cu.labiofam.client.model;

/** Datos de identidad y permisos activos en el cliente tras iniciar sesión. */
public record SesionUsuario(String nombreCompleto, String nombreUsuario, String rol, Long centroId, String centro) {
    public String rolVisible() {
        return switch (rol == null ? "" : rol) {
            case "RESPONSABLE_CENTRO" -> "Responsable de centro";
            case "ESPECIALISTA_PRODUCCION" -> "Especialista de producción";
            case "DIRECTIVO" -> "Directivo";
            case "ADMINISTRADOR" -> "Administrador";
            default -> rol;
        };
    }
}
