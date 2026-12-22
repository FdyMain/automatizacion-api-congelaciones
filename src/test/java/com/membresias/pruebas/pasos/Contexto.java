package com.membresias.pruebas.pasos;

import com.membresias.emulador.Defecto;
import com.membresias.emulador.Emulador;
import com.membresias.pruebas.clientes.ClienteHttp;
import com.membresias.pruebas.clientes.CongelacionesCliente;
import com.membresias.pruebas.clientes.ControlCliente;
import com.membresias.pruebas.clientes.PagosCliente;
import com.membresias.pruebas.clientes.Respuesta;
import java.time.LocalDate;
import java.util.List;

/**
 * Lo que comparten los pasos de un mismo escenario. Cucumber crea uno nuevo por escenario, con su
 * propio emulador, así que ninguno depende de los datos, la fecha o los fallos que dejó otro.
 *
 * @author Fredy Ardila
 */
public class Contexto {

    private Emulador emulador;

    CongelacionesCliente api;
    PagosCliente pagos;
    ControlCliente control;

    String afiliadoId;
    String congelacionId;
    LocalDate hoy;
    List<Respuesta> respuestas;

    void iniciar(ClienteHttp http) {
        emulador = Emulador.iniciar(Defecto.leer(System.getProperty("defectos")));
        api = new CongelacionesCliente(http, emulador.urlCongelaciones());
        pagos = new PagosCliente(http, emulador.urlPagos());
        control = new ControlCliente(http, emulador.urlCongelaciones());
    }

    void cerrar() {
        if (emulador != null) {
            emulador.close();
        }
    }
}
