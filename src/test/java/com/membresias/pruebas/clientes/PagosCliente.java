package com.membresias.pruebas.clientes;

import com.membresias.emulador.pagos.FalloPagos;
import java.time.LocalDate;
import java.util.Map;
import java.util.stream.StreamSupport;

/**
 * Consulta lo que recibió el proveedor de pagos emulado y programa sus fallos.
 *
 * @author Fredy Ardila
 */
public final class PagosCliente {

    private final ClienteHttp http;
    private final String url;

    public PagosCliente(ClienteHttp http, String url) {
        this.http = http;
        this.url = url;
    }

    public Respuesta suspensiones() {
        return http.enviar(new Peticion("GET", url + "/emulador/suspensiones", null));
    }

    public Respuesta confirmaciones() {
        return http.enviar(new Peticion("GET", url + "/emulador/confirmaciones", null));
    }

    public long cobros(String afiliadoId, LocalDate fecha) {
        Respuesta cobros = http.enviar(new Peticion("GET", url + "/emulador/cobros", null));
        return StreamSupport.stream(cobros.cuerpo().spliterator(), false)
                .filter(cobro -> cobro.path("afiliadoId").asText().equals(afiliadoId))
                .filter(cobro -> cobro.path("fecha").asText().equals(fecha.toString()))
                .count();
    }

    public void programarFallo(FalloPagos fallo) {
        http.enviar(new Peticion("PUT", url + "/emulador/fallo", Map.of("tipo", fallo)));
    }
}
