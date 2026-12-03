package cu.labiofam.client.model;

import java.util.List;

/** Opciones disponibles para filtrar reportes. */
public record FiltrosReporte(List<OpcionFiltro> productos, List<OpcionFiltro> centros) {
    public FiltrosReporte {
        productos = List.copyOf(productos);
        centros = List.copyOf(centros);
    }
}
