package com.membresias.emulador;

import com.membresias.emulador.congelaciones.CongelacionesApi;
import com.membresias.emulador.congelaciones.CongelacionesServicio;
import com.membresias.emulador.pagos.PagosApi;
import com.membresias.emulador.pagos.PagosCliente;
import java.util.Set;

/**
 * Arranca y detiene los dos servicios emulados: la API de congelaciones y el proveedor de pagos.
 *
 * @author Fredy Ardila
 */
public final class Emulador implements AutoCloseable {

    private static final int PUERTO_LIBRE = 0;

    private final PagosApi pagos;
    private final CongelacionesApi congelaciones;

    private Emulador(int puertoCongelaciones, int puertoPagos, Set<Defecto> defectos) {
        pagos = new PagosApi(puertoPagos);
        CongelacionesServicio servicio =
                new CongelacionesServicio(new PagosCliente(pagos.url()), defectos);
        congelaciones = new CongelacionesApi(puertoCongelaciones, servicio);
        pagos.confirmarEn(congelaciones.url());
    }

    /** Usa puertos libres, así que varias ejecuciones pueden convivir en el mismo equipo. */
    public static Emulador iniciar(Set<Defecto> defectos) {
        return new Emulador(PUERTO_LIBRE, PUERTO_LIBRE, defectos);
    }

    public String urlCongelaciones() {
        return congelaciones.url();
    }

    public String urlPagos() {
        return pagos.url();
    }

    @Override
    public void close() {
        congelaciones.close();
        pagos.close();
    }

    /** Modo manual: puertos fijos y en marcha hasta pulsar Ctrl+C. */
    public static void main(String[] args) throws InterruptedException {
        Emulador emulador =
                new Emulador(8080, 8081, Defecto.leer(System.getProperty("defectos")));
        System.out.println("API de congelaciones: " + emulador.urlCongelaciones());
        System.out.println("Proveedor de pagos:   " + emulador.urlPagos());
        Thread.currentThread().join();
    }
}
