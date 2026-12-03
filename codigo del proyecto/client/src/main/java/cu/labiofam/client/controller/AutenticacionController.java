package cu.labiofam.client.controller;

import cu.labiofam.client.model.SesionUsuario;
import cu.labiofam.client.model.Credenciales;
import cu.labiofam.client.model.AdministradorInicialFormulario;
import cu.labiofam.client.service.ApiClient;
import cu.labiofam.shared.validation.TextRules;
import java.util.Map;

/** Coordina inicio de sesión, alta inicial del administrador y datos de sesión. */
public final class AutenticacionController {
    private final ApiClient api;

    public AutenticacionController() { this(ApiClient.getInstance()); }
    AutenticacionController(ApiClient api) { this.api = api; }

    public boolean existeAdministrador() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.checkAdminExists();
    }

    public void crearAdministradorInicial(AdministradorInicialFormulario form)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, String> errors = validarAdministradorInicial(form);
        if (!errors.isEmpty()) throw new ValidationException(errors);
        api.createInitialAdmin(TextRules.normalizeSpaces(form.nombreCompleto()), form.usuario().trim(), form.contrasena());
    }

    public Map<String, String> validarAdministradorInicial(AdministradorInicialFormulario form) {
        Map<String, String> errors = new java.util.HashMap<>();
        String name = TextRules.normalizeSpaces(form.nombreCompleto());
        String username = form.usuario() == null ? "" : form.usuario().trim();
        String password = form.contrasena() == null ? "" : form.contrasena();
        String confirmation = form.confirmacion() == null ? "" : form.confirmacion();
        if (name.isEmpty()) errors.put("nombre", "Escriba el nombre completo.");
        else if (name.length() < 3 || name.length() > 60) errors.put("nombre", "El nombre debe tener entre 3 y 60 caracteres.");
        else if (!TextRules.hasOnlyPersonNameChars(name)) {
            errors.put("nombre", "El nombre solo puede contener letras, espacios, guion y apóstrofo.");
        }
        if (username.isEmpty()) errors.put("usuario", "Escriba el nombre de usuario.");
        else if (!username.matches("^[a-z0-9._]{3,30}$")) errors.put("usuario", "El usuario debe tener entre 3 y 30 caracteres: letras minúsculas, números, punto o guion bajo.");
        if (password.isEmpty()) errors.put("contrasena", "Escriba la contraseña.");
        else if (password.length() < 6 || password.length() > 30) errors.put("contrasena", "La contraseña debe tener entre 6 y 30 caracteres.");
        if (confirmation.isEmpty()) errors.put("confirmacion", "Confirme la contraseña.");
        else if (!confirmation.equals(password)) errors.put("confirmacion", "Las contraseñas no coinciden.");
        return errors;
    }

    public Map<String, String> validarCredenciales(Credenciales form) {
        Map<String, String> errors = new java.util.HashMap<>();
        String username = form.usuario() == null ? "" : form.usuario().trim();
        String password = form.contrasena() == null ? "" : form.contrasena();
        if (username.isEmpty()) errors.put("usuario", "Escriba su usuario.");
        else if (username.length() > 30) errors.put("usuario", "El usuario no puede superar 30 caracteres.");
        if (password.isEmpty()) errors.put("contrasena", "Escriba su contraseña.");
        else if (password.length() > 30) errors.put("contrasena", "La contraseña no puede superar 30 caracteres.");
        return errors;
    }

    public void iniciarSesion(Credenciales form) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, String> errors = validarCredenciales(form);
        if (!errors.isEmpty()) throw new ValidationException(errors);
        api.login(form.usuario().trim(), form.contrasena());
    }

    public void cerrarSesion() { api.clearSession(); }

    public SesionUsuario sesionActual() {
        return new SesionUsuario(api.getFullName(), api.getUsername(), api.getRole(), api.getCenterId(), api.getCenterName());
    }

    public Map<String, Object> resumenPendiente() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        return api.getPendingSummary();
    }

    public static final class ValidationException extends RuntimeException {
        private final Map<String, String> errors;
        public ValidationException(Map<String, String> errors) {
            super("Revise los datos introducidos.");
            this.errors = Map.copyOf(errors);
        }
        public Map<String, String> errors() { return errors; }
    }
}
