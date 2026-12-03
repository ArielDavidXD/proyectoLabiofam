package cu.labiofam.client.model;

import java.util.List;

/** Datos de captura para crear o modificar un centro. */
public record CentroFormulario(String nombre, String tipoUnidadProductiva, List<Long> productoIds) {
    public CentroFormulario { productoIds = List.copyOf(productoIds); }
}
