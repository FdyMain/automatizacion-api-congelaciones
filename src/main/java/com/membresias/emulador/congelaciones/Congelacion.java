package com.membresias.emulador.congelaciones;

import java.time.LocalDate;

/**
 * Congelación guardada.
 *
 * @param fechasCorridas indica si ya se sumaron sus días; evita sumarlos otra vez en un reintento
 * @author Fredy Ardila
 */
public record Congelacion(
        String id,
        String afiliadoId,
        LocalDate inicio,
        int dias,
        Estado estado,
        boolean fechasCorridas) {

    public enum Estado {
        PROGRAMADA,
        ACTIVA
    }

    /** Último día congelado. Los dos extremos cuentan. */
    LocalDate fin() {
        return inicio.plusDays(dias - 1L);
    }

    boolean cubre(LocalDate dia) {
        return !dia.isBefore(inicio) && !dia.isAfter(fin());
    }

    boolean seCruzaCon(LocalDate otroInicio, LocalDate otroFin) {
        return !otroFin.isBefore(inicio) && !otroInicio.isAfter(fin());
    }

    int diasEn(int anio) {
        return (int) inicio.datesUntil(fin().plusDays(1)).filter(d -> d.getYear() == anio).count();
    }

    Congelacion conFechasCorridas() {
        return new Congelacion(id, afiliadoId, inicio, dias, estado, true);
    }

    Congelacion activada() {
        return new Congelacion(id, afiliadoId, inicio, dias, Estado.ACTIVA, fechasCorridas);
    }
}
