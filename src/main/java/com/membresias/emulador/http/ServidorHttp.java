package com.membresias.emulador.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Servidor HTTP mínimo sobre el del JDK: asocia método y ruta con una función.
 *
 * @author Fredy Ardila
 */
public final class ServidorHttp implements AutoCloseable {

    private record Ruta(String metodo, Pattern patron, Function<Peticion, Respuesta> accion) {}

    private final HttpServer servidor;
    private final ExecutorService hilos = Executors.newCachedThreadPool();
    private final List<Ruta> rutas = new ArrayList<>();

    public ServidorHttp(int puerto) {
        try {
            servidor =
                    HttpServer.create(
                            new InetSocketAddress(InetAddress.getLoopbackAddress(), puerto), 0);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo abrir el puerto " + puerto, e);
        }
        servidor.setExecutor(hilos);
        servidor.createContext("/", this::atender);
    }

    /** Registra una ruta. {id} acepta cualquier identificador, por ejemplo /membresias/{id}. */
    public ServidorHttp ruta(String metodo, String ruta, Function<Peticion, Respuesta> accion) {
        Pattern patron = Pattern.compile(ruta.replace("{id}", "([^/]+)"));
        rutas.add(new Ruta(metodo, patron, accion));
        return this;
    }

    public ServidorHttp iniciar() {
        servidor.start();
        return this;
    }

    public String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @Override
    public void close() {
        servidor.stop(0);
        hilos.shutdownNow();
    }

    private void atender(HttpExchange intercambio) throws IOException {
        try (intercambio) {
            Respuesta respuesta = resolver(intercambio);
            if (respuesta != Respuesta.SIN_RESPUESTA) {
                escribir(intercambio, respuesta);
            }
        }
    }

    private Respuesta resolver(HttpExchange intercambio) {
        try {
            for (Ruta ruta : rutas) {
                Matcher coincidencia = ruta.patron().matcher(intercambio.getRequestURI().getPath());
                if (ruta.metodo().equals(intercambio.getRequestMethod()) && coincidencia.matches()) {
                    String id = coincidencia.groupCount() > 0 ? coincidencia.group(1) : null;
                    return ruta.accion().apply(leer(intercambio, id));
                }
            }
            throw new ErrorHttp(404, "RUTA_NO_EXISTE", "La ruta no existe");
        } catch (ErrorHttp e) {
            return new Respuesta(e.estado(), e.cuerpo());
        } catch (RuntimeException | IOException e) {
            return new Respuesta(500, new ErrorHttp.Cuerpo("ERROR_INTERNO", String.valueOf(e.getMessage())));
        }
    }

    private static Peticion leer(HttpExchange intercambio, String id) throws IOException {
        return new Peticion(
                id,
                parametros(intercambio.getRequestURI().getRawQuery()),
                intercambio.getRequestHeaders().getFirst("Idempotency-Key"),
                intercambio.getRequestBody().readAllBytes());
    }

    private static Map<String, String> parametros(String consulta) {
        Map<String, String> parametros = new HashMap<>();
        if (consulta != null) {
            for (String par : consulta.split("&")) {
                String[] partes = par.split("=", 2);
                String valor = partes.length > 1 ? partes[1] : "";
                parametros.put(partes[0], URLDecoder.decode(valor, StandardCharsets.UTF_8));
            }
        }
        return parametros;
    }

    private static void escribir(HttpExchange intercambio, Respuesta respuesta) throws IOException {
        if (respuesta.cuerpo() == null) {
            intercambio.sendResponseHeaders(respuesta.estado(), -1);
            return;
        }
        byte[] cuerpo = Json.MAPPER.writeValueAsBytes(respuesta.cuerpo());
        intercambio.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        intercambio.sendResponseHeaders(respuesta.estado(), cuerpo.length);
        intercambio.getResponseBody().write(cuerpo);
    }
}
