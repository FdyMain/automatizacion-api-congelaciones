package com.membresias.emulador.http;

/**
 * Error que se convierte en una respuesta con código HTTP, código de negocio y mensaje.
 *
 * @author Fredy Ardila
 */
public class ErrorHttp extends RuntimeException {

    private final int estado;
    private final String codigo;

    public ErrorHttp(int estado, String codigo, String mensaje) {
        super(mensaje);
        this.estado = estado;
        this.codigo = codigo;
    }

    public int estado() {
        return estado;
    }

    public Cuerpo cuerpo() {
        return new Cuerpo(codigo, getMessage());
    }

    public record Cuerpo(String codigo, String mensaje) {}
}
