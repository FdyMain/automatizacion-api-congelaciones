package com.membresias.pruebas.clientes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Rutas de negocio de la API de congelaciones.
 *
 * @author Fredy Ardila
 */
public final class CongelacionesCliente {

    private final ClienteHttp http;
    private final String url;

    public CongelacionesCliente(ClienteHttp http, String url) {
        this.http = http;
        this.url = url;
    }

    public Respuesta consultarMembresia(String afiliadoId) {
        return http.enviar(new Peticion("GET", url + "/membresias/" + afiliadoId, null));
    }

    public Respuesta consultarCongelacion(String id) {
        return http.enviar(new Peticion("GET", url + "/congelaciones/" + id, null));
    }

    public Respuesta listarCongelaciones(String afiliadoId) {
        return http.enviar(new Peticion("GET", url + "/congelaciones?afiliado=" + afiliadoId, null));
    }

    public Respuesta solicitar(String afiliadoId, LocalDate inicio, int dias) {
        return http.enviar(solicitud(afiliadoId, inicio, dias));
    }

    public List<Respuesta> solicitarALaVez(List<Peticion> solicitudes) {
        return http.enviarALaVez(solicitudes);
    }

    public Peticion solicitud(String afiliadoId, LocalDate inicio, int dias) {
        return new Peticion(
                "POST",
                url + "/congelaciones",
                Map.of("afiliadoId", afiliadoId, "inicio", inicio, "dias", dias));
    }
}
