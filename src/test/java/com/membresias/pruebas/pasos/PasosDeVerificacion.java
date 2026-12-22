package com.membresias.pruebas.pasos;

import static org.assertj.core.api.Assertions.assertThat;

import com.membresias.pruebas.clientes.Respuesta;
import io.cucumber.java.es.Entonces;
import java.time.LocalDate;

/**
 * Pasos "Entonces": comparan lo que hizo el sistema con lo que exige la regla.
 *
 * @author Fredy Ardila
 */
public class PasosDeVerificacion {

    private final Contexto contexto;

    public PasosDeVerificacion(Contexto contexto) {
        this.contexto = contexto;
    }

    @Entonces("^GET /membresias/\\{id} responde (\\d+) con vencimiento (\\d{2}/\\d{2}/\\d{4})$")
    public void vencimiento(int codigo, LocalDate esperado) {
        assertThat(consultarMembresia(codigo).fecha("vencimiento"))
                .as("vencimiento de la membresía")
                .isEqualTo(esperado);
    }

    @Entonces("^GET /membresias/\\{id} responde (\\d+) con próximo cobro (\\d{2}/\\d{2}/\\d{4})$")
    public void proximoCobro(int codigo, LocalDate esperado) {
        assertThat(consultarMembresia(codigo).fecha("proximoCobro"))
                .as("próximo cobro")
                .isEqualTo(esperado);
    }

    @Entonces("^GET /congelaciones/\\{id} responde (\\d+) con estado \"([^\"]+)\"$")
    public void estadoDeLaCongelacion(int codigo, String estado) {
        Respuesta congelacion = contexto.api.consultarCongelacion(contexto.congelacionId);
        comprobarCodigo(congelacion, codigo);
        assertThat(congelacion.texto("estado")).as("estado de la congelación").isEqualTo(estado);
    }

    @Entonces("el simulador de Pagos registra una sola suspensión")
    public void unaSolaSuspension() {
        assertThat(contexto.pagos.suspensiones().cantidad()).as("suspensiones en Pagos").isEqualTo(1);
    }

    @Entonces("el simulador de Pagos no registra cobros el {fecha}")
    public void sinCobros(LocalDate fecha) {
        comprobarCobros(fecha, 0);
    }

    @Entonces("el simulador de Pagos registra un cobro el {fecha}")
    public void unCobro(LocalDate fecha) {
        comprobarCobros(fecha, 1);
    }

    @Entonces("^el resultado es código (\\d+)$")
    public void resultado(int codigo) {
        comprobarCodigo(contexto.respuestas.get(0), codigo);
    }

    @Entonces("^el resultado es código (\\d+), (\\w+)$")
    public void resultadoConError(int codigo, String error) {
        Respuesta respuesta = contexto.respuestas.get(0);
        comprobarCodigo(respuesta, codigo);
        assertThat(respuesta.texto("codigo")).as("código de error").isEqualTo(error);
    }

    @Entonces("quedan {int} congelaciones guardadas")
    public void congelacionesGuardadas(int cantidad) {
        assertThat(contexto.api.listarCongelaciones(contexto.afiliadoId).cantidad())
                .as("congelaciones guardadas")
                .isEqualTo(cantidad);
    }

    @Entonces("^una responde (\\d+) y la otra (\\d+) con (\\w+)$")
    public void unaAceptadaYOtraRechazada(int aceptada, int rechazada, String error) {
        assertThat(contexto.respuestas)
                .extracting(Respuesta::estado)
                .as("códigos HTTP")
                .containsExactlyInAnyOrder(aceptada, rechazada);
        assertThat(contexto.respuestas)
                .filteredOn(respuesta -> respuesta.estado() == rechazada)
                .extracting(respuesta -> respuesta.texto("codigo"))
                .as("código de error")
                .containsExactly(error);
    }

    @Entonces("^GET /congelaciones\\?afiliado=\\{id} muestra solo una de las dos$")
    public void soloUnaGuardada() {
        congelacionesGuardadas(1);
    }

    @Entonces("^al afiliado le quedan (\\d+) días de cupo en \\d{4}$")
    public void cupoDisponible(int dias) {
        assertThat(consultarMembresia(200).numero("cupoDisponible")).as("cupo disponible").isEqualTo(dias);
    }

    private Respuesta consultarMembresia(int codigo) {
        Respuesta membresia = contexto.api.consultarMembresia(contexto.afiliadoId);
        comprobarCodigo(membresia, codigo);
        return membresia;
    }

    private void comprobarCobros(LocalDate fecha, int cantidad) {
        assertThat(contexto.pagos.cobros(contexto.afiliadoId, fecha))
                .as("cobros en Pagos")
                .isEqualTo(cantidad);
    }

    private static void comprobarCodigo(Respuesta respuesta, int codigo) {
        assertThat(respuesta.estado()).as("código HTTP").isEqualTo(codigo);
    }
}
