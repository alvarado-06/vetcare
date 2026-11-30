package com.vetcare.controller;

import com.vetcare.security.UsuarioAutenticado;
import com.vetcare.service.PanelService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Inicio de sesión, panel principal y página de acceso denegado. */
@Controller
public class InicioController {

    private final PanelService panel;

    public InicioController(PanelService panel) {
        this.panel = panel;
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return usuario != null ? "redirect:/panel" : "login";
    }

    @GetMapping("/")
    public String raiz() {
        return "redirect:/panel";
    }

    @GetMapping("/panel")
    public String panel(@AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("ind", panel.indicadores(usuario));
        return "panel";
    }

    /** Acepta cualquier método: un POST rechazado (por ejemplo, sin token CSRF) también se reenvía aquí. */
    @RequestMapping("/acceso-denegado")
    public String accesoDenegado(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "error/403";
    }
}
