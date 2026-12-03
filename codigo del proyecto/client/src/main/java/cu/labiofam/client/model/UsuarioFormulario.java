package cu.labiofam.client.model;

/** Valores introducidos al crear o modificar una cuenta. */
public record UsuarioFormulario(
    String nombreCompleto,
    String nombreUsuario,
    String rol,
    Long centroId,
    String contrasena,
    String confirmacionContrasena
) { }
