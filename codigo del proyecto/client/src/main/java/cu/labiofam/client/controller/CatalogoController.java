package cu.labiofam.client.controller;

import cu.labiofam.client.service.ApiClient;
import cu.labiofam.client.model.CentroFormulario;
import cu.labiofam.client.model.CentroCatalogo;
import cu.labiofam.client.model.Producto;
import cu.labiofam.client.model.ProductoFormulario;
import cu.labiofam.shared.validation.TextRules;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordina las consultas y cambios de los catálogos de centros y productos. */
public final class CatalogoController {
    private final ApiClient api;

    public CatalogoController() { this(ApiClient.getInstance()); }
    CatalogoController(ApiClient api) { this.api = api; }

    public List<CentroCatalogo> listarCentros() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<CentroCatalogo> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList("/api/catalog/centros");
        if (rows != null) for (Map<String, Object> row : rows) result.add(CentroCatalogo.fromApi(row));
        return result;
    }

    public List<Producto> listarProductos() throws ApiClient.NoConnectionException, ApiClient.ApiException {
        List<Producto> result = new ArrayList<>();
        List<Map<String, Object>> rows = api.getList("/api/catalog/productos");
        if (rows != null) for (Map<String, Object> row : rows) result.add(Producto.fromApi(row));
        return result;
    }

    public Map<String, String> validarCentro(CentroFormulario form) {
        Map<String, String> errors = new HashMap<>();
        String name = TextRules.normalizeSpaces(form.nombre());
        if (name.isEmpty()) errors.put("nombre", "Escriba el nombre del centro.");
        else if (name.length() < 3 || name.length() > 60) errors.put("nombre", "El nombre debe tener entre 3 y 60 caracteres.");
        else if (!TextRules.hasLetter(name)) errors.put("nombre", "El nombre debe contener al menos una letra.");
        if (form.tipoUnidadProductiva() == null) errors.put("tipo", "Seleccione el tipo de unidad productiva.");
        if (form.productoIds() == null || form.productoIds().isEmpty()) {
            errors.put("productos", "Seleccione al menos un producto que fabrique el centro.");
        }
        return errors;
    }

    public void guardarCentro(Long id, CentroFormulario form) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> data = new HashMap<>();
        data.put("nombre", TextRules.normalizeSpaces(form.nombre()));
        data.put("tipo_unidad_productiva", form.tipoUnidadProductiva());
        data.put("producto_ids", new ArrayList<>(form.productoIds()));
        if (id == null) api.post("/api/catalog/centros", data);
        else api.put("/api/catalog/centros/" + id, data);
    }

    public Map<String, String> validarProducto(ProductoFormulario form) {
        Map<String, String> errors = new HashMap<>();
        String name = TextRules.normalizeSpaces(form.nombre());
        if (name.isEmpty()) errors.put("nombre", "Escriba el nombre del producto.");
        else if (name.length() < 3 || name.length() > 60) errors.put("nombre", "El nombre debe tener entre 3 y 60 caracteres.");
        else if (!TextRules.hasLetter(name)) errors.put("nombre", "El nombre debe contener al menos una letra.");
        String priceText = form.precio() == null ? "" : form.precio().trim();
        if (priceText.isEmpty()) errors.put("precio", "Escriba el precio unitario.");
        else {
            try {
                BigDecimal price = new BigDecimal(priceText.replace(',', '.'));
                if (price.signum() <= 0) errors.put("precio", "El precio unitario debe ser un número mayor que cero.");
                else if (price.scale() > 4) errors.put("precio", "El precio unitario admite hasta 4 decimales.");
                else if (price.compareTo(new BigDecimal("999999.9999")) > 0) errors.put("precio", "El precio unitario no puede superar 999 999,9999.");
            } catch (NumberFormatException ex) {
                errors.put("precio", "El precio unitario debe ser un número mayor que cero.");
            }
        }
        return errors;
    }

    public void guardarProducto(Long id, ProductoFormulario form) throws ApiClient.NoConnectionException, ApiClient.ApiException {
        Map<String, Object> data = new HashMap<>();
        data.put("nombre", TextRules.normalizeSpaces(form.nombre()));
        data.put("unidad", form.unidad());
        data.put("precio", new BigDecimal(form.precio().trim().replace(',', '.')).toPlainString());
        data.put("origen", form.origen());
        if (id == null) api.post("/api/catalog/productos", data);
        else api.put("/api/catalog/productos/" + id, data);
    }

    public void cambiarEstado(String resource, long id, boolean active)
        throws ApiClient.NoConnectionException, ApiClient.ApiException {
        if (!"centros".equals(resource) && !"productos".equals(resource)) {
            throw new IllegalArgumentException("Catálogo no reconocido: " + resource);
        }
        api.patch("/api/catalog/" + resource + "/" + id + "/active", Map.of("active", active));
    }
}
