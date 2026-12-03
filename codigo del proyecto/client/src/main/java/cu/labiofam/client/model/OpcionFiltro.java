package cu.labiofam.client.model;

/** Opción identificable presentada en los filtros de reportes. */
public record OpcionFiltro(Long id, String nombre) {
    @Override public String toString() { return nombre; }
}
