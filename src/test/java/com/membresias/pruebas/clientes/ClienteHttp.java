package com.membresias.pruebas.clientes;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.membresias.emulador.http.Json;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Envía peticiones con Playwright y deja cada petición y respuesta en el informe de Allure.
 *
 * @author Fredy Ardila
 */
public final class ClienteHttp implements AutoCloseable {

    /** Las pruebas de API no abren navegadores, así que no hace falta descargarlos. */
    private static final Playwright.CreateOptions SIN_NAVEGADORES =
            new Playwright.CreateOptions().setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1"));

    private static final int ESPERA_MAXIMA_MS = 10_000;
    private static final ObjectMapper JSON = Json.MAPPER;

    private final Playwright playwright = Playwright.create(SIN_NAVEGADORES);
    private final APIRequestContext contexto = crearContexto(playwright);

    public Respuesta enviar(Peticion peticion) {
        Respuesta respuesta = ejecutar(contexto, peticion);
        adjuntar(peticion, respuesta);
        return respuesta;
    }

    /**
     * Envía varias peticiones al mismo tiempo. Playwright no admite compartir una instancia entre
     * hilos, por eso cada hilo crea la suya; la barrera los suelta a la vez cuando todos están listos.
     */
    public List<Respuesta> enviarALaVez(List<Peticion> peticiones) {
        ExecutorService hilos = Executors.newFixedThreadPool(peticiones.size());
        try {
            CyclicBarrier salida = new CyclicBarrier(peticiones.size());
            List<Callable<Respuesta>> tareas = new ArrayList<>();
            for (Peticion peticion : peticiones) {
                tareas.add(() -> ejecutarTrasBarrera(peticion, salida));
            }
            List<Respuesta> respuestas = new ArrayList<>();
            for (Future<Respuesta> futura : hilos.invokeAll(tareas)) {
                respuestas.add(futura.get());
            }
            // Allure asocia los adjuntos al hilo de la prueba, así que se agregan al final desde aquí.
            for (int i = 0; i < peticiones.size(); i++) {
                adjuntar(peticiones.get(i), respuestas.get(i));
            }
            return respuestas;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envío simultáneo interrumpido", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Falló una petición simultánea", e.getCause());
        } finally {
            hilos.shutdownNow();
        }
    }

    @Override
    public void close() {
        playwright.close();
    }

    private static Respuesta ejecutarTrasBarrera(Peticion peticion, CyclicBarrier salida)
            throws Exception {
        try (Playwright propio = Playwright.create(SIN_NAVEGADORES)) {
            APIRequestContext contexto = crearContexto(propio);
            salida.await(30, TimeUnit.SECONDS);
            return ejecutar(contexto, peticion);
        }
    }

    private static APIRequestContext crearContexto(Playwright playwright) {
        return playwright
                .request()
                .newContext(new APIRequest.NewContextOptions().setTimeout(ESPERA_MAXIMA_MS));
    }

    private static Respuesta ejecutar(APIRequestContext contexto, Peticion peticion) {
        RequestOptions opciones = RequestOptions.create().setMethod(peticion.metodo());
        if (peticion.cuerpo() != null) {
            opciones.setHeader("Content-Type", "application/json");
            opciones.setData(escribir(peticion.cuerpo()));
        }
        APIResponse respuesta = contexto.fetch(peticion.url(), opciones);
        return new Respuesta(respuesta.status(), leer(respuesta.text()));
    }

    private static void adjuntar(Peticion peticion, Respuesta respuesta) {
        if (peticion.cuerpo() != null) {
            adjuntarJson("Petición: " + peticion, escribir(peticion.cuerpo()));
        }
        String cuerpo =
                respuesta.cuerpo().isMissingNode() ? "\"(sin cuerpo)\"" : escribir(respuesta.cuerpo());
        adjuntarJson("Respuesta %d: %s".formatted(respuesta.estado(), peticion), cuerpo);
    }

    private static void adjuntarJson(String nombre, String json) {
        Allure.attachment(
                nombre, "application/json", json, AttachmentOptions.withFileExtension(".json"));
    }

    private static String escribir(Object valor) {
        try {
            return JSON.writerWithDefaultPrettyPrinter().writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("No se pudo convertir a JSON", e);
        }
    }

    private static JsonNode leer(String texto) {
        try {
            return texto.isBlank() ? MissingNode.getInstance() : JSON.readTree(texto);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("La respuesta no es JSON: " + texto, e);
        }
    }
}
