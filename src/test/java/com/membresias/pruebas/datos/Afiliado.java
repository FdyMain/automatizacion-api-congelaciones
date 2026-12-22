package com.membresias.pruebas.datos;

import java.time.LocalDate;

/**
 * Afiliado ficticio. Parte de un caso válido y cada escenario cambia solo lo que le importa.
 *
 * @author Fredy Ardila
 */
public record Afiliado(
        String afiliadoId,
        boolean activa,
        boolean pagoPendiente,
        LocalDate vencimiento,
        LocalDate proximoCobro,
        int diasUsados) {

    /** Activo, sin pagos pendientes y sin congelaciones en el año. */
    public static Afiliado valido() {
        LocalDate vencimiento = LocalDate.of(2026, 3, 31);
        return new Afiliado("AF-001", true, false, vencimiento, vencimiento, 0);
    }

    public Afiliado conVencimientoEl(LocalDate fecha) {
        return new Afiliado(afiliadoId, activa, pagoPendiente, fecha, proximoCobro, diasUsados);
    }

    public Afiliado conCobroEl(LocalDate fecha) {
        return new Afiliado(afiliadoId, activa, pagoPendiente, vencimiento, fecha, diasUsados);
    }

    public Afiliado conDiasUsados(int dias) {
        return new Afiliado(afiliadoId, activa, pagoPendiente, vencimiento, proximoCobro, dias);
    }
}
