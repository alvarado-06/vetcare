package com.vetcare.exception;

/**
 * Una regla de negocio impidió la operación. Si {@code campo} no es nulo,
 * el controlador muestra el mensaje junto a ese campo del formulario (RF-19).
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
