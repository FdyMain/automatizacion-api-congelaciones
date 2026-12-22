package com.membresias.pruebas.pasos;

import com.membresias.pruebas.clientes.ClienteHttp;
import io.cucumber.java.After;
import io.cucumber.java.AfterAll;
import io.cucumber.java.Before;
import io.cucumber.java.BeforeAll;
import io.cucumber.java.ParameterType;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Lo que ocurre antes y después de los escenarios, y los tipos propios que usan los pasos.
 *
 * @author Fredy Ardila
 */
public class Ganchos {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static ClienteHttp http;

    private final Contexto contexto;

    public Ganchos(Contexto contexto) {
        this.contexto = contexto;
    }

    @BeforeAll
    public static void abrirPlaywright() {
        http = new ClienteHttp();
    }

    @AfterAll
    public static void cerrarPlaywright() {
        if (http != null) {
            http.close();
        }
    }

    @Before
    public void iniciarEmulador() {
        contexto.iniciar(http);
    }

    @After
    public void detenerEmulador() {
        contexto.cerrar();
    }

    /** Convierte 10/03/2026 en una fecha. En los pasos se escribe {fecha}. */
    @ParameterType("\\d{2}/\\d{2}/\\d{4}")
    public LocalDate fecha(String texto) {
        return aFecha(texto);
    }

    static LocalDate aFecha(String texto) {
        return LocalDate.parse(texto, FORMATO);
    }
}
