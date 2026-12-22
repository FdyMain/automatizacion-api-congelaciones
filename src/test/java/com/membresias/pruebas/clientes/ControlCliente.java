package com.membresias.pruebas.clientes;

import com.membresias.pruebas.datos.Afiliado;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Prepara el escenario en el emulador: datos, fecha y procesos nocturnos.
 *
 * @author Fredy Ardila
 */
public final class ControlCliente {

    private final ClienteHttp http;
    private final String url;

    public ControlCliente(ClienteHttp http, String url) {
        this.http = http;
        this.url = url + "/emulador";
    }

    public void registrar(Afiliado afiliado) {
        exigirExito(http.enviar(new Peticion("POST", url + "/afiliados", afiliado)));
    }

    public void fijarReloj(LocalDateTime fechaHora) {
        exigirExito(
                http.enviar(new Peticion("PUT", url + "/reloj", Map.of("fechaHora", fechaHora))));
    }

    public Respuesta ejecutarLambda() {
        return http.enviar(ejecucionDeLambda());
    }

    public List<Respuesta> ejecutarLambdaDosVecesALaVez() {
        return http.enviarALaVez(List.of(ejecucionDeLambda(), ejecucionDeLambda()));
    }

    public void provocarCaidaDeLambda() {
        exigirExito(http.enviar(new Peticion("PUT", url + "/lambda/caida", null)));
    }

    public void ejecutarCobros() {
        exigirExito(http.enviar(new Peticion("POST", url + "/cobros/ejecuciones", null)));
    }

    private Peticion ejecucionDeLambda() {
        return new Peticion("POST", url + "/lambda/ejecuciones", null);
    }

    /** Si la preparación falla, la prueba debe decirlo así y no parecer un error de negocio. */
    private static void exigirExito(Respuesta respuesta) {
        if (respuesta.estado() / 100 != 2) {
            throw new IllegalStateException("El emulador no pudo preparar el escenario: " + respuesta);
        }
    }
}
