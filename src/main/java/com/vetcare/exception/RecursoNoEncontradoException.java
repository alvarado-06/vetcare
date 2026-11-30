package com.vetcare.exception;

/** El registro solicitado no existe; se muestra la página 404 amigable (RF-20). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
