package com.membresias.emulador.pagos;

import com.membresias.emulador.http.ClienteJson;
import com.membresias.emulador.http.ErrorHttp;
import com.membresias.emulador.http.Peticion;
import com.membresias.emulador.http.Respuesta;
import com.membresias.emulador.http.ServidorHttp;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Proveedor de pagos emulado. Guarda lo que recibe para que las pruebas lo consulten y puede fallar
 * a pedido. Dos peticiones con la misma Idempotency-Key cuentan como una sola operación.
 *
 * @author Fredy Ardila
 */
public final class PagosApi implements AutoCloseable {

    record Suspension(String congelacionId, String afiliadoId) {}

    record Cobro(String afiliadoId, LocalDate fecha) {}

    record Fallo(FalloPagos tipo) {}

    record Confirmacion(String congelacionId) {}

    private final Map<String, Suspension> suspensiones = new ConcurrentHashMap<>();
    private final Map<String, Cobro> cobros = new ConcurrentHashMap<>();
    private final List<Confirmacion> confirmaciones = new CopyOnWriteArrayList<>();
    private final AtomicReference<FalloPagos> fallo = new AtomicReference<>(FalloPagos.NINGUNO);

    private final ClienteJson http = new ClienteJson();
    private final ServidorHttp servidor;
    private volatile String urlCongelaciones;

    public PagosApi(int puerto) {
        servidor =
                new ServidorHttp(puerto)
                        // API del proveedor
                        .ruta("POST", "/suspensiones", this::suspender)
                        .ruta("POST", "/cobros", this::cobrar)
                        // Control de la prueba
                        .ruta("GET", "/emulador/suspensiones", p -> Respuesta.ok(suspensiones.values()))
                        .ruta("GET", "/emulador/cobros", p -> Respuesta.ok(cobros.values()))
                        .ruta("GET", "/emulador/confirmaciones", p -> Respuesta.ok(confirmaciones))
                        .ruta("PUT", "/emulador/fallo", this::programarFallo)
                        .iniciar();
    }

    /** Dirección a la que se envían las confirmaciones de suspensión. */
    public void confirmarEn(String url) {
        urlCongelaciones = url;
    }

    public String url() {
        return servidor.url();
    }

    @Override
    public void close() {
        servidor.close();
    }

    private Respuesta suspender(Peticion peticion) {
        Suspension suspension = peticion.leer(Suspension.class);
        FalloPagos falloActual = fallo.getAndSet(FalloPagos.NINGUNO);

        if (falloActual == FalloPagos.ERROR_500) {
            throw new ErrorHttp(500, "ERROR_PROVEEDOR", "Fallo interno del proveedor");
        }
        suspensiones.putIfAbsent(peticion.claveIdempotencia(), suspension);
        if (falloActual == FalloPagos.RESPUESTA_PERDIDA) {
            return Respuesta.SIN_RESPUESTA;
        }
        confirmar(suspension);
        if (falloActual == FalloPagos.CONFIRMACION_DOBLE) {
            confirmar(suspension);
        }
        return Respuesta.ok(suspension);
    }

    private void confirmar(Suspension suspension) {
        Confirmacion confirmacion = new Confirmacion(suspension.congelacionId());
        confirmaciones.add(confirmacion);
        http.enviar(
                urlCongelaciones + "/pagos/confirmaciones", suspension.congelacionId(), confirmacion);
    }

    private Respuesta cobrar(Peticion peticion) {
        Cobro cobro = peticion.leer(Cobro.class);
        cobros.putIfAbsent(peticion.claveIdempotencia(), cobro);
        return Respuesta.creado(cobro);
    }

    private Respuesta programarFallo(Peticion peticion) {
        fallo.set(peticion.leer(Fallo.class).tipo());
        return Respuesta.sinContenido();
    }
}
