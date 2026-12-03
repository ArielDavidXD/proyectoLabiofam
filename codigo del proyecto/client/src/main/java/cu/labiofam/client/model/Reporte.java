package cu.labiofam.client.model;

import java.util.List;

/** Datos tipados de los reportes estadísticos. */
public record Reporte(String tipo, int anio, int mes, List<FilaReporte> filas,
                      List<FilaComparacion> produccion, List<FilaComparacion> agua) {
    public Reporte {
        filas = List.copyOf(filas);
        produccion = List.copyOf(produccion);
        agua = List.copyOf(agua);
    }
}
