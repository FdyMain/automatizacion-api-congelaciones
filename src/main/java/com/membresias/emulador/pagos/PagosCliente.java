package com.membresias.emulador.pagos;

import com.membresias.emulador.http.ClienteJson;
import java.time.LocalDate;

/**
 * Lo que el microservicio usa para hablar con el proveedor de pagos.
 *
 * @author Fredy Ardila
 */
public final class PagosCliente {

    private final ClienteJson http = new ClienteJson();
    private final String url;

    public PagosCliente(String url) {
        this.url = url;
    }

    /** La clave de idempotencia permite reintentar sin crear otra suspensión. */
    public void suspender(String clave, String congelacionId, String afiliadoId) {
        http.enviar(url + "/suspensiones", clave, new PagosApi.Suspension(congelacionId, afiliadoId));
    }

    public void cobrar(String afiliadoId, LocalDate fecha) {
        http.enviar(url + "/cobros", afiliadoId + "-" + fecha, new PagosApi.Cobro(afiliadoId, fecha));
    }
}
