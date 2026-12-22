package com.membresias.emulador.congelaciones;

import com.membresias.emulador.Defecto;
import com.membresias.emulador.http.ErrorHttp;
import com.membresias.emulador.pagos.PagosCliente;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Reglas de negocio, proceso nocturno (Lambda) y proceso de cobros. Los datos viven en memoria.
 *
 * @author Fredy Ardila
 */
public final class CongelacionesServicio {

    static final int DIAS_MINIMOS = 7;
    static final int DIAS_MAXIMOS = 60;
    static final int CUPO_ANUAL = 90;
    static final int DIAS_DE_ANTICIPACION = 30;

    private final PagosCliente pagos;
    private final Set<Defecto> defectos;

    private final Map<String, Membresia> membresias = new ConcurrentHashMap<>();
    private final Map<String, Congelacion> congelaciones = new ConcurrentHashMap<>();
    private final AtomicInteger consecutivo = new AtomicInteger();

    /** Protege validar y guardar como una sola operación. Nunca se retiene al llamar a Pagos. */
    private final Object candado = new Object();

    private volatile LocalDateTime ahora = LocalDateTime.now();
    private volatile boolean lambdaSeCae;

    public CongelacionesServicio(PagosCliente pagos, Set<Defecto> defectos) {
        this.pagos = pagos;
        this.defectos = defectos;
    }

    // ---------------------------------------------------------------- Consultas

    Membresia membresia(String afiliadoId) {
        Membresia membresia = membresias.get(afiliadoId);
        if (membresia == null) {
            throw new ErrorHttp(404, "AFILIADO_NO_EXISTE", "No existe el afiliado " + afiliadoId);
        }
        return membresia;
    }

    Congelacion congelacion(String id) {
        Congelacion congelacion = congelaciones.get(id);
        if (congelacion == null) {
            throw new ErrorHttp(404, "CONGELACION_NO_EXISTE", "No existe la congelación " + id);
        }
        return congelacion;
    }

    List<Congelacion> congelacionesDe(String afiliadoId) {
        return congelaciones.values().stream()
                .filter(c -> c.afiliadoId().equals(afiliadoId))
                .toList();
    }

    /** Días que el afiliado todavía puede congelar en el año calendario indicado. */
    int cupoDisponible(Membresia membresia, int anio) {
        int previos = anio == ahora.getYear() ? membresia.diasUsados() : 0;
        int guardados =
                congelacionesDe(membresia.afiliadoId()).stream().mapToInt(c -> c.diasEn(anio)).sum();
        return CUPO_ANUAL - previos - guardados;
    }

    int cupoDisponible(Membresia membresia) {
        return cupoDisponible(membresia, ahora.getYear());
    }

    // ---------------------------------------------------------------- Solicitud

    Congelacion solicitar(String afiliadoId, LocalDate inicio, int dias) {
        if (defectos.contains(Defecto.CUPO_SIN_BLOQUEO)) {
            return validarYGuardar(afiliadoId, inicio, dias);
        }
        synchronized (candado) {
            return validarYGuardar(afiliadoId, inicio, dias);
        }
    }

    private Congelacion validarYGuardar(String afiliadoId, LocalDate inicio, int dias) {
        Membresia membresia = membresia(afiliadoId);
        Congelacion nueva =
                new Congelacion(
                        "CONG-" + consecutivo.incrementAndGet(),
                        afiliadoId,
                        inicio,
                        dias,
                        Congelacion.Estado.PROGRAMADA,
                        false);

        validarMembresia(membresia);
        validarDuracion(dias);
        validarInicio(inicio);
        validarCruces(nueva);
        validarCupo(membresia, nueva);

        if (defectos.contains(Defecto.CUPO_SIN_BLOQUEO)) {
            pausar(); // Hace visible la carrera entre validar y guardar.
        }
        congelaciones.put(nueva.id(), nueva);
        return nueva;
    }

    private static void validarMembresia(Membresia membresia) {
        if (!membresia.activa()) {
            throw new ErrorHttp(422, "MEMBRESIA_INACTIVA", "La membresía no está activa");
        }
        if (membresia.pagoPendiente()) {
            throw new ErrorHttp(422, "PAGO_PENDIENTE", "El afiliado tiene pagos pendientes");
        }
    }

    private void validarDuracion(int dias) {
        int maximo = defectos.contains(Defecto.A) ? DIAS_MAXIMOS - 1 : DIAS_MAXIMOS;
        if (dias < DIAS_MINIMOS || dias > maximo) {
            throw new ErrorHttp(
                    422,
                    "DURACION_INVALIDA",
                    "La duración debe estar entre %d y %d días".formatted(DIAS_MINIMOS, DIAS_MAXIMOS));
        }
    }

    private void validarInicio(LocalDate inicio) {
        LocalDate hoy = ahora.toLocalDate();
        if (!inicio.isAfter(hoy) || inicio.isAfter(hoy.plusDays(DIAS_DE_ANTICIPACION))) {
            throw new ErrorHttp(
                    422, "FECHA_INICIO_INVALIDA", "El inicio debe ser entre mañana y 30 días después");
        }
    }

    private void validarCruces(Congelacion nueva) {
        for (Congelacion otra : congelacionesDe(nueva.afiliadoId())) {
            if (otra.seCruzaCon(nueva.inicio(), nueva.fin())) {
                throw new ErrorHttp(409, "CONGELACION_CRUZADA", "Se cruza con " + otra.id());
            }
        }
    }

    private void validarCupo(Membresia membresia, Congelacion nueva) {
        for (int anio = nueva.inicio().getYear(); anio <= nueva.fin().getYear(); anio++) {
            if (nueva.diasEn(anio) > cupoDisponible(membresia, anio)) {
                throw new ErrorHttp(
                        422, "CUPO_ANUAL_SUPERADO", "Supera los " + CUPO_ANUAL + " días por año");
            }
        }
    }

    // ---------------------------------------------------------------- Lambda

    /** Activa las congelaciones que ya deben empezar. Se puede repetir sin duplicar efectos. */
    void ejecutarLambda() {
        LocalDate hoy = ahora.toLocalDate();
        congelaciones.values().stream()
                .filter(c -> c.cubre(hoy))
                .filter(c -> c.estado() == Congelacion.Estado.PROGRAMADA || defectos.contains(Defecto.B))
                .forEach(this::procesar);
    }

    private void procesar(Congelacion congelacion) {
        correrFechas(congelacion.id());
        if (lambdaSeCae) {
            lambdaSeCae = false; // La caída ocurre una sola vez.
            throw new IllegalStateException("La Lambda se cayó antes de avisar a Pagos");
        }
        String clave =
                defectos.contains(Defecto.PAGO_SIN_CLAVE)
                        ? UUID.randomUUID().toString()
                        : congelacion.id();
        pagos.suspender(clave, congelacion.id(), congelacion.afiliadoId());
    }

    private void correrFechas(String id) {
        synchronized (candado) {
            Congelacion congelacion = congelacion(id);
            if (congelacion.fechasCorridas() && !defectos.contains(Defecto.B)) {
                return;
            }
            membresias.computeIfPresent(
                    congelacion.afiliadoId(), (clave, m) -> m.correrFechas(congelacion.dias()));
            congelaciones.put(id, congelacion.conFechasCorridas());
        }
    }

    /** Pagos confirmó la suspensión. Recibir la confirmación repetida no cambia nada. */
    void confirmarSuspension(String id) {
        synchronized (candado) {
            congelaciones.put(id, congelacion(id).activada());
        }
    }

    // ---------------------------------------------------------------- Cobros

    /** Cobra a quienes les corresponde hoy, salvo que una congelación cubra el día. */
    void ejecutarCobros() {
        LocalDate hoy = ahora.toLocalDate();
        for (Membresia membresia : membresias.values()) {
            if (membresia.proximoCobro().equals(hoy) && !estaCongelada(membresia, hoy)) {
                pagos.cobrar(membresia.afiliadoId(), hoy);
                membresias.computeIfPresent(membresia.afiliadoId(), (clave, m) -> m.cobrada());
            }
        }
    }

    private boolean estaCongelada(Membresia membresia, LocalDate dia) {
        return congelacionesDe(membresia.afiliadoId()).stream()
                .filter(c -> c.cubre(dia))
                .anyMatch(
                        c ->
                                !defectos.contains(Defecto.COBRO_PRIMER_DIA)
                                        || c.estado() == Congelacion.Estado.ACTIVA);
    }

    // ---------------------------------------------------------------- Control de la prueba

    void registrar(Membresia membresia) {
        membresias.put(membresia.afiliadoId(), membresia);
    }

    void fijarReloj(LocalDateTime fechaHora) {
        ahora = fechaHora;
    }

    void provocarCaidaDeLambda() {
        lambdaSeCae = true;
    }

    private static void pausar() {
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
