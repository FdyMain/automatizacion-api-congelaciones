package com.membresias.pruebas.pasos;

import com.membresias.emulador.pagos.FalloPagos;
import java.util.Arrays;

/**
 * Fallos del caso 2, con lo que debe verse después de la primera ejecución si de verdad ocurrieron.
 *
 * @author Fredy Ardila
 */
enum FalloDeActivacion {
    RESPUESTA_PERDIDA(
            "Pagos suspende el cobro, pero su respuesta no llega", FalloPagos.RESPUESTA_PERDIDA, 500, 1, 0),
    ERROR_500("Pagos responde con error 500", FalloPagos.ERROR_500, 500, 0, 0),
    CONFIRMACION_DOBLE(
            "Pagos envía dos veces la misma confirmación", FalloPagos.CONFIRMACION_DOBLE, 204, 1, 2),
    CAIDA_DE_LAMBDA(
            "la Lambda se cae tras correr la fecha y sin avisar", FalloPagos.NINGUNO, 500, 0, 0);

    final String descripcion;
    final FalloPagos falloPagos;
    final int codigoLambda;
    final int suspensiones;
    final int confirmaciones;

    FalloDeActivacion(
            String descripcion,
            FalloPagos falloPagos,
            int codigoLambda,
            int suspensiones,
            int confirmaciones) {
        this.descripcion = descripcion;
        this.falloPagos = falloPagos;
        this.codigoLambda = codigoLambda;
        this.suspensiones = suspensiones;
        this.confirmaciones = confirmaciones;
    }

    static FalloDeActivacion segun(String descripcion) {
        return Arrays.stream(values())
                .filter(fallo -> fallo.descripcion.equals(descripcion))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Fallo desconocido: " + descripcion));
    }
}
