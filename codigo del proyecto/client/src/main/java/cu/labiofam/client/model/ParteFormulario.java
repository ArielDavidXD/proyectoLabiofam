package cu.labiofam.client.model;

import java.util.List;

/** Datos del parte que el responsable completa antes de guardarlo o enviarlo. */
public record ParteFormulario(
    int year,
    int month,
    Long partId,
    long version,
    String waterM3,
    String observations,
    List<LineaParteFormulario> lines
) {
    public ParteFormulario {
        lines = List.copyOf(lines);
    }
}
