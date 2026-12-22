package com.membresias.pruebas.pasos;

import static org.assertj.core.api.Assertions.assertThat;

import com.membresias.pruebas.clientes.Respuesta;
import com.membresias.pruebas.datos.Afiliado;
import io.cucumber.java.es.Dado;
import java.time.LocalDate;

/**
 * Pasos "Dado": dejan listo el escenario.
 *
 * @author Fredy Ardila
 */
public class PasosDePreparacion {

    private final Contexto contexto;

    public PasosDePreparacion(Contexto contexto) {
        this.contexto = contexto;
    }

    @Dado("un afiliado cuya membresía vence el {fecha}")
    public void afiliadoConVencimiento(LocalDate vencimiento) {
        registrar(Afiliado.valido().conVencimientoEl(vencimiento));
    }

    @Dado("un afiliado con fecha de cobro el {fecha}")
    public void afiliadoConFechaDeCobro(LocalDate cobro) {
        registrar(Afiliado.valido().conCobroEl(cobro));
    }

    @Dado("un afiliado activo, sin pagos pendientes y sin congelaciones en el año")
    public void afiliadoValido() {
        registrar(Afiliado.valido());
    }

    @Dado("un afiliado que ya usó {int} días de congelación en {int}")
    public void afiliadoConDiasUsados(int dias, int anio) {
        fijarFecha(LocalDate.of(anio, 1, 1));
        registrar(Afiliado.valido().conDiasUsados(dias));
    }

    @Dado("una congelación de {int} días que empieza el {fecha}")
    public void congelacionProgramada(int dias, LocalDate inicio) {
        fijarFecha(inicio.minusDays(5));
        Respuesta creada = contexto.api.solicitar(contexto.afiliadoId, inicio, dias);
        if (creada.estado() != 201) {
            throw new IllegalStateException("No se pudo programar la congelación: " + creada);
        }
        contexto.congelacionId = creada.texto("id");
        contexto.hoy = inicio;
    }

    /** Provoca el fallo en la primera ejecución y comprueba que de verdad ocurrió. */
    @Dado("^que durante la activación ocurre este fallo: (.+)$")
    public void falloDuranteLaActivacion(String descripcion) {
        FalloDeActivacion fallo = FalloDeActivacion.segun(descripcion);
        if (fallo == FalloDeActivacion.CAIDA_DE_LAMBDA) {
            contexto.control.provocarCaidaDeLambda();
        } else {
            contexto.pagos.programarFallo(fallo.falloPagos);
        }
        contexto.control.fijarReloj(contexto.hoy.atTime(1, 0));

        assertThat(contexto.control.ejecutarLambda().estado())
                .as("código HTTP de la primera ejecución")
                .isEqualTo(fallo.codigoLambda);
        assertThat(contexto.pagos.suspensiones().cantidad())
                .as("suspensiones tras el fallo")
                .isEqualTo(fallo.suspensiones);
        assertThat(contexto.pagos.confirmaciones().cantidad())
                .as("confirmaciones tras el fallo")
                .isEqualTo(fallo.confirmaciones);
    }

    private void registrar(Afiliado afiliado) {
        contexto.control.registrar(afiliado);
        contexto.afiliadoId = afiliado.afiliadoId();
    }

    private void fijarFecha(LocalDate fecha) {
        contexto.control.fijarReloj(fecha.atTime(10, 0));
        contexto.hoy = fecha;
    }
}
