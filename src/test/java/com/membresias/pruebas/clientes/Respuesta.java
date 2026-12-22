package com.membresias.pruebas.clientes;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;

/**
 * Respuesta recibida: código HTTP y cuerpo JSON.
 *
 * @author Fredy Ardila
 */
public record Respuesta(int estado, JsonNode cuerpo) {

    public String texto(String campo) {
        return cuerpo.path(campo).asText();
    }

    public int numero(String campo) {
        return cuerpo.path(campo).asInt();
    }

    public LocalDate fecha(String campo) {
        return LocalDate.parse(texto(campo));
    }

    /** Cantidad de elementos cuando el cuerpo es una lista. */
    public int cantidad() {
        return cuerpo.size();
    }
}
