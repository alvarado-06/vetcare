package com.vetcare.controller;

import com.vetcare.service.CatalogoService;
import com.vetcare.service.EstadoBaseDatosService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Consultas de administración: usuarios, servicios y estado de la base de datos. */
@Controller
public class AdministracionController {

    private final CatalogoService catalogo;
    private final EstadoBaseDatosService estadoBd;

    public AdministracionController(CatalogoService catalogo, EstadoBaseDatosService estadoBd) {
        this.catalogo = catalogo;
        this.estadoBd = estadoBd;
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", catalogo.usuarios());
        model.addAttribute("veterinarios", catalogo.todosLosVeterinarios());
        return "usuarios/lista";
    }

    @GetMapping("/servicios")
    public String servicios(Model model) {
        model.addAttribute("servicios", catalogo.todosLosServicios());
        return "servicios/lista";
    }

    /** Evidencia de la conexión entre la aplicación y MySQL. */
    @GetMapping("/sistema/estado-bd")
    public String estadoBaseDatos(Model model) throws Exception {
        model.addAttribute("conexion", estadoBd.conexion());
        model.addAttribute("tablas", estadoBd.registrosPorTabla());
        return "sistema/estado-bd";
    }
}
