package cu.labiofam.client.controller;

import cu.labiofam.client.model.Centro;
import cu.labiofam.client.model.Usuario;
import cu.labiofam.client.model.UsuarioFormulario;
import cu.labiofam.client.service.ApiClient;
import cu.labiofam.shared.validation.TextRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordina la gestión de usuarios entre las vistas y la API del servidor. */
public final class UsuarioController {
    private final ApiClient api;

    public UsuarioController() {
        this(ApiClient.getInstance());
    }

    UsuarioController(ApiClient api) {
        this.api = api;
    }

    public List<Usuario> listarUsuarios() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<Usuario> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList("/api/users");
        if (rows != null) {
            for (Map<String, Object> row : rows) result.add(Usuario.fromApi(row));
        }
        return result;
    }

    public List<Centro> listarCentrosActivos() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<Centro> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList("/api/users/centers");
        if (rows != null) {
            for (Map<String, Object> row : rows) result.add(Centro.fromApi(row));
        }
        return result;
    }

    public Map<String, String> validar(UsuarioFormulario form, boolean edicion) {
        Map<String, String> errors = new HashMap<>();
        String name = TextRules.normalizeSpaces(form.nombreCompleto());
        String username = trim(form.nombreUsuario());

        if (name.isEmpty()) errors.put("nombre", "Escriba el nombre completo.");
        else if (name.length() < 3 || name.length() > 60) errors.put("nombre", "El nombre debe tener entre 3 y 60 caracteres.");
        else if (!TextRules.hasOnlyPersonNameChars(name)) {
            errors.put("nombre", "El nombre solo puede contener letras, espacios, guion y apóstrofo.");
        }

        if (!edicion) {
            if (username.isEmpty()) errors.put("usuario", "Escriba el nombre de usuario.");
            else if (!username.matches("^[a-z0-9._]{3,30}$")) {
                errors.put("usuario", "El usuario debe tener entre 3 y 30 caracteres: letras minúsculas, números, punto o guion bajo.");
            }
            String password = form.contrasena() == null ? "" : form.contrasena();
            String confirmation = form.confirmacionContrasena() == null ? "" : form.confirmacionContrasena();
            if (password.isEmpty()) errors.put("contrasena", "Escriba la contraseña.");
            else if (password.length() < 6 || password.length() > 30) errors.put("contrasena", "La contraseña debe tener entre 6 y 30 caracteres.");
            if (confirmation.isEmpty()) errors.put("confirmacion", "Confirme la contraseña.");
            else if (!confirmation.equals(password)) errors.put("confirmacion", "Las contraseñas no coinciden.");
        }

        if ("RESPONSABLE_CENTRO".equals(form.rol()) && form.centroId() == null) {
            errors.put("centro", "Seleccione el centro.");
        }
        return errors;
    }

    public void guardar(Long userId, UsuarioFormulario form)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        boolean edit = userId != null;
        Map<String, String> errors = validar(form, edit);
        if (!errors.isEmpty()) throw new ValidationException(errors);

        Map<String, Object> body = new HashMap<>();
        body.put("fullName", TextRules.normalizeSpaces(form.nombreCompleto()));
        body.put("role", form.rol());
        if (form.centroId() != null) body.put("centerId", form.centroId());
        if (edit) {
            api.put("/api/users/" + userId, body);
        } else {
            body.put("username", form.nombreUsuario().trim());
            body.put("password", form.contrasena());
            api.post("/api/users", body);
        }
    }

    public void cambiarEstado(Usuario usuario, boolean activo)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        api.patch("/api/users/" + usuario.id() + "/active", Map.of("active", activo));
    }

    public Map<String, String> validarContrasena(String password, String confirmation) {
        Map<String, String> errors = new HashMap<>();
        String pass = password == null ? "" : password;
        String confirm = confirmation == null ? "" : confirmation;
        if (pass.isEmpty()) errors.put("contrasena", "Escriba la nueva contraseña.");
        else if (pass.length() < 6 || pass.length() > 30) {
            errors.put("contrasena", "La contraseña debe tener entre 6 y 30 caracteres.");
        }
        if (confirm.isEmpty()) errors.put("confirmacion", "Confirme la contraseña.");
        else if (!confirm.equals(pass)) errors.put("confirmacion", "Las contraseñas no coinciden.");
        return errors;
    }

    public void restablecerContrasena(long userId, String password)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        api.put("/api/users/" + userId + "/password", Map.of("password", password));
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static final class ValidationException extends RuntimeException {
        private final Map<String, String> errors;

        public ValidationException(Map<String, String> errors) {
            super("Revise los datos del usuario.");
            this.errors = Map.copyOf(errors);
        }

        public Map<String, String> errors() { return errors; }
    }
}
