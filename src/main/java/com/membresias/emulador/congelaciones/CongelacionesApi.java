package com.membresias.emulador.congelaciones;

import com.membresias.emulador.http.ErrorHttp;
import com.membresias.emulador.http.Peticion;
import com.membresias.emulador.http.Respuesta;
import com.membresias.emulador.http.ServidorHttp;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Rutas HTTP del microservicio. Las que empiezan por /emulador no existirían en el servicio real:
 * sirven para preparar datos, fijar la fecha y lanzar los procesos nocturnos.
 *
 * @author Fredy Ardila
 */
public final class CongelacionesApi implements AutoCloseable {

    record Solicitud(String afiliadoId, LocalDate inicio, int dias) {}

    record Confirmacion(String congelacionId) {}

    record Reloj(LocalDateTime fechaHora) {}

    record EstadoMembresia(
            String afiliadoId,
            boolean activa,
            LocalDate vencimiento,
            LocalDate proximoCobro,
            int cupoDisponible) {}

    private final CongelacionesServicio servicio;
    private final ServidorHttp servidor;

    public CongelacionesApi(int puerto, CongelacionesServicio servicio) {
        this.servicio = servicio;
        this.servidor =
                new ServidorHttp(puerto)
                        // API de negocio
                        .ruta("GET", "/membresias/{id}", this::consultarMembresia)
                        .ruta("POST", "/congelaciones", this::solicitar)
                        .ruta("GET", "/congelaciones", this::listar)
                        .ruta("GET", "/congelaciones/{id}", this::consultarCongelacion)
                        .ruta("POST", "/pagos/confirmaciones", this::confirmar)
                        // Control de la prueba
                        .ruta("POST", "/emulador/afiliados", this::registrarAfiliado)
                        .ruta("PUT", "/emulador/reloj", this::fijarReloj)
                        .ruta("POST", "/emulador/lambda/ejecuciones", this::ejecutarLambda)
                        .ruta("PUT", "/emulador/lambda/caida", this::provocarCaida)
                        .ruta("POST", "/emulador/cobros/ejecuciones", this::ejecutarCobros)
                        .iniciar();
    }

    public String url() {
        return servidor.url();
    }

    @Override
    public void close() {
        servidor.close();
    }

    private Respuesta consultarMembresia(Peticion peticion) {
        Membresia m = servicio.membresia(peticion.id());
        return Respuesta.ok(
                new EstadoMembresia(
                        m.afiliadoId(),
                        m.activa(),
                        m.vencimiento(),
                        m.proximoCobro(),
                        servicio.cupoDisponible(m)));
    }

    private Respuesta solicitar(Peticion peticion) {
        Solicitud s = peticion.leer(Solicitud.class);
        if (s.afiliadoId() == null || s.inicio() == null) {
            throw new ErrorHttp(400, "CUERPO_INVALIDO", "afiliadoId e inicio son obligatorios");
        }
        return Respuesta.creado(servicio.solicitar(s.afiliadoId(), s.inicio(), s.dias()));
    }

    private Respuesta listar(Peticion peticion) {
        return Respuesta.ok(servicio.congelacionesDe(peticion.parametros().get("afiliado")));
    }

    private Respuesta consultarCongelacion(Peticion peticion) {
        return Respuesta.ok(servicio.congelacion(peticion.id()));
    }

    private Respuesta confirmar(Peticion peticion) {
        servicio.confirmarSuspension(peticion.leer(Confirmacion.class).congelacionId());
        return Respuesta.sinContenido();
    }

    private Respuesta registrarAfiliado(Peticion peticion) {
        servicio.registrar(peticion.leer(Membresia.class));
        return Respuesta.sinContenido();
    }

    private Respuesta fijarReloj(Peticion peticion) {
        servicio.fijarReloj(peticion.leer(Reloj.class).fechaHora());
        return Respuesta.sinContenido();
    }

    private Respuesta ejecutarLambda(Peticion peticion) {
        servicio.ejecutarLambda();
        return Respuesta.sinContenido();
    }

    private Respuesta provocarCaida(Peticion peticion) {
        servicio.provocarCaidaDeLambda();
        return Respuesta.sinContenido();
    }

    private Respuesta ejecutarCobros(Peticion peticion) {
        servicio.ejecutarCobros();
        return Respuesta.sinContenido();
    }
}
