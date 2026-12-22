package com.membresias.emulador.pagos;

/**
 * Fallos que el proveedor puede cometer en la siguiente suspensión. Cada uno ocurre una sola vez.
 *
 * @author Fredy Ardila
 */
public enum FalloPagos {
    NINGUNO,
    /** Registra la suspensión, pero corta la conexión sin contestar ni confirmar. */
    RESPUESTA_PERDIDA,
    /** Contesta 500 y no registra nada. */
    ERROR_500,
    /** Registra la suspensión y la confirma dos veces. */
    CONFIRMACION_DOBLE
}
