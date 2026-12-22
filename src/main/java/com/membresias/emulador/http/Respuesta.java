package com.membresias.emulador.http;

/**
 * Respuesta que devuelve una ruta.
 *
 * @author Fredy Ardila
 */
public record Respuesta(int estado, Object cuerpo) {

    /** Valor especial: el servidor corta la conexión sin contestar. */
    public static final Respuesta SIN_RESPUESTA = new Respuesta(0, null);

    public static Respuesta ok(Object cuerpo) {
        return new Respuesta(200, cuerpo);
    }

    public static Respuesta creado(Object cuerpo) {
        return new Respuesta(201, cuerpo);
    }

    public static Respuesta sinContenido() {
        return new Respuesta(204, null);
    }
}
