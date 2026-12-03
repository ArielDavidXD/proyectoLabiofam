package cu.labiofam.client.model;

import java.math.BigDecimal;

/** Notificación recibida desde la API del servidor. */
public record Notificacion(
    long id,
    String type,
    String element,
    int year,
    int month,
    BigDecimal actual,
    BigDecimal target,
    BigDecimal compliance,
    String date,
    boolean read
) { }
