package com.membresias.emulador.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.Map;

/**
 * Petición recibida: el identificador de la ruta, los parámetros, la clave de idempotencia y el cuerpo.
 *
 * @author Fredy Ardila
 */
public record Peticion(
        String id, Map<String, String> parametros, String claveIdempotencia, byte[] cuerpo) {

    public <T> T leer(Class<T> tipo) {
        try {
            T valor = Json.MAPPER.readValue(cuerpo, tipo);
            if (valor == null) {
                throw new ErrorHttp(400, "CUERPO_INVALIDO", "Falta el cuerpo de la petición");
            }
            return valor;
        } catch (JsonProcessingException e) {
            throw new ErrorHttp(400, "CUERPO_INVALIDO", "El cuerpo no es un JSON válido");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
