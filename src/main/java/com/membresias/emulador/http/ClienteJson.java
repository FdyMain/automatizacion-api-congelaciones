package com.membresias.emulador.http;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Envía un POST con JSON de un servicio emulado al otro y exige una respuesta 2xx.
 *
 * @author Fredy Ardila
 */
public final class ClienteJson {

    private static final Duration ESPERA = Duration.ofSeconds(2);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(ESPERA).build();

    public void enviar(String url, String claveIdempotencia, Object cuerpo) {
        try {
            HttpRequest peticion =
                    HttpRequest.newBuilder(URI.create(url))
                            .timeout(ESPERA)
                            .header("Content-Type", "application/json")
                            .header("Idempotency-Key", claveIdempotencia)
                            .POST(HttpRequest.BodyPublishers.ofByteArray(Json.MAPPER.writeValueAsBytes(cuerpo)))
                            .build();
            int estado = http.send(peticion, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (estado / 100 != 2) {
                throw new IllegalStateException(url + " respondió " + estado);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(url + " no respondió", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envío interrumpido", e);
        }
    }
}
