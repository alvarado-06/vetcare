package com.vetcare.controller;

import com.vetcare.security.UsuarioAutenticado;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Pone a la persona conectada en todas las vistas: el menú la muestra con su rol (RNF-02). */
@ControllerAdvice
public class UsuarioActualAdvice {

    @ModelAttribute("usuarioActual")
    public UsuarioAutenticado usuarioActual(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return usuario;
    }
}
