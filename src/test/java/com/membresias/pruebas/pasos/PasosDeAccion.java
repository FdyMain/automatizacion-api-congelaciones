package com.membresias.pruebas.pasos;

import static org.assertj.core.api.Assertions.assertThat;

import com.membresias.pruebas.clientes.Peticion;
import com.membresias.pruebas.clientes.Respuesta;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.es.Cuando;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Pasos "Cuando": ejecutan lo que se quiere probar.
 *
 * @author Fredy Ardila
 */
public class PasosDeAccion {

    private static final int SIN_CONTENIDO = 204;
    private static final LocalDate DIA_DE_SOLICITUD = LocalDate.of(2026, 3, 5);

    private final Contexto contexto;

    public PasosDeAccion(Contexto contexto) {
        this.contexto = contexto;
    }

    @Cuando("la Lambda procesa esa congelación dos veces el {fecha}")
    public void lambdaDosVeces(LocalDate fecha) {
        fijarReloj(fecha, LocalTime.of(1, 0));
        ejecutarLambda();
        ejecutarLambda();
    }

    @Cuando("dos ejecuciones de la Lambda procesan esa congelación a la vez el {fecha}")
    public void lambdaDosVecesALaVez(LocalDate fecha) {
        fijarReloj(fecha, LocalTime.of(1, 0));
        assertThat(contexto.control.ejecutarLambdaDosVecesALaVez())
                .extracting(Respuesta::estado)
                .as("códigos HTTP de la Lambda")
                .containsOnly(SIN_CONTENIDO);
    }

    @Cuando("la Lambda se ejecuta de nuevo el mismo día")
    public void lambdaDeNuevo() {
        ejecutarLambda();
    }

    @Cuando("^la Lambda se ejecuta a la (\\d{2}:\\d{2})$")
    public void lambdaALaHora(String hora) {
        fijarReloj(contexto.hoy, LocalTime.parse(hora));
        ejecutarLambda();
    }

    @Cuando("^el proceso de cobros se ejecuta el (\\d{2}/\\d{2}/\\d{4}) a las (\\d{2}:\\d{2})$")
    public void ejecutarCobros(LocalDate fecha, String hora) {
        fijarReloj(fecha, LocalTime.parse(hora));
        contexto.control.ejecutarCobros();
    }

    @Cuando("solicita {int} días por API")
    public void solicitarPorApi(int dias) {
        fijarReloj(DIA_DE_SOLICITUD, LocalTime.of(10, 0));
        LocalDate inicio = DIA_DE_SOLICITUD.plusDays(5);
        contexto.respuestas = List.of(contexto.api.solicitar(contexto.afiliadoId, inicio, dias));
    }

    @Cuando("^el (\\d{2}/\\d{2}/\\d{4}) envía al mismo tiempo dos POST /congelaciones:$")
    public void solicitarALaVez(LocalDate fecha, DataTable tabla) {
        fijarReloj(fecha, LocalTime.of(10, 0));
        List<Peticion> solicitudes =
                tabla.asMaps().stream()
                        .map(
                                fila ->
                                        contexto.api.solicitud(
                                                contexto.afiliadoId,
                                                Ganchos.aFecha(fila.get("inicio")),
                                                Integer.parseInt(fila.get("dias"))))
                        .toList();
        contexto.respuestas = contexto.api.solicitarALaVez(solicitudes);
    }

    private void ejecutarLambda() {
        assertThat(contexto.control.ejecutarLambda().estado())
                .as("código HTTP de la Lambda")
                .isEqualTo(SIN_CONTENIDO);
    }

    private void fijarReloj(LocalDate fecha, LocalTime hora) {
        contexto.control.fijarReloj(fecha.atTime(hora));
        contexto.hoy = fecha;
    }
}
