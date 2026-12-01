package com.vetcare.controller;

import com.vetcare.service.EstadoBaseDatosService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Estado de la conexión con la base de datos (solo administrador). */
@Controller
public class AdministracionController {

    private final EstadoBaseDatosService estadoBd;

    public AdministracionController(EstadoBaseDatosService estadoBd) {
        this.estadoBd = estadoBd;
    }

    /** Evidencia de la conexión entre la aplicación y MySQL. */
    @GetMapping("/sistema/estado-bd")
    public String estadoBaseDatos(Model model) throws Exception {
        model.addAttribute("conexion", estadoBd.conexion());
        model.addAttribute("tablas", estadoBd.registrosPorTabla());
        return "sistema/estado-bd";
    }
}
