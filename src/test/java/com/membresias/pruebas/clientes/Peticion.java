package com.membresias.pruebas.clientes;

/**
 * Petición que una prueba quiere enviar. El cuerpo puede ser nulo.
 *
 * @author Fredy Ardila
 */
public record Peticion(String metodo, String url, Object cuerpo) {

    @Override
    public String toString() {
        return metodo + " " + url.replaceFirst("^https?://[^/]+", "");
    }
}
