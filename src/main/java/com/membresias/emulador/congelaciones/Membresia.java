package com.membresias.emulador.congelaciones;

import java.time.LocalDate;

/**
 * Membresía de un afiliado.
 *
 * @param diasUsados días de congelación consumidos en el año antes de empezar la prueba
 * @author Fredy Ardila
 */
public record Membresia(
        String afiliadoId,
        boolean activa,
        boolean pagoPendiente,
        LocalDate vencimiento,
        LocalDate proximoCobro,
        int diasUsados) {

    Membresia correrFechas(int dias) {
        return new Membresia(
                afiliadoId,
                activa,
                pagoPendiente,
                vencimiento.plusDays(dias),
                proximoCobro.plusDays(dias),
                diasUsados);
    }

    Membresia cobrada() {
        return new Membresia(
                afiliadoId, activa, pagoPendiente, vencimiento, proximoCobro.plusMonths(1), diasUsados);
    }
}
