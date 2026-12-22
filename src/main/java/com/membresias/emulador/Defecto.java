package com.membresias.emulador;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Errores que el emulador comete a propósito. A y B son los hallazgos del caso y están activos por
 * defecto; los demás son hipotéticos y sirven para comprobar que las pruebas los detectarían.
 *
 * @author Fredy Ardila
 */
public enum Defecto {
    /** Hallazgo A: rechaza una congelación de exactamente 60 días. */
    A,
    /** Hallazgo B: procesar dos veces la misma congelación corre las fechas dos veces. */
    B,
    /** Hipotético: cada reintento avisa a Pagos con una clave nueva. */
    PAGO_SIN_CLAVE,
    /** Hipotético: el cobro solo se detiene si la congelación ya está ACTIVA. */
    COBRO_PRIMER_DIA,
    /** Hipotético: el cupo se valida sin bloquear las solicitudes simultáneas. */
    CUPO_SIN_BLOQUEO;

    /** Lo que hace hoy el backend según el caso: es el comportamiento si no se indica otra cosa. */
    public static final Set<Defecto> HALLAZGOS = Set.of(A, B);

    /**
     * Lee una lista separada por comas, por ejemplo "A,B". "ninguno" da el comportamiento correcto y
     * no indicar nada deja los hallazgos. Un nombre desconocido es un error.
     */
    public static Set<Defecto> leer(String texto) {
        if (texto == null || texto.isBlank()) {
            return HALLAZGOS;
        }
        if (texto.trim().equals("ninguno")) {
            return Set.of();
        }
        return Arrays.stream(texto.split(","))
                .map(String::trim)
                .map(Defecto::valueOf)
                .collect(Collectors.toUnmodifiableSet());
    }
}
