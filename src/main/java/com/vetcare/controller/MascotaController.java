package com.vetcare.controller;

import com.vetcare.service.MascotaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/mascotas")
public class MascotaController {

    private final MascotaService mascotas;

    public MascotaController(MascotaService mascotas) {
        this.mascotas = mascotas;
    }

    @GetMapping
    public String lista(@RequestParam(defaultValue = "") String q,
                        @RequestParam(required = false) Short especie,
                        @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("pagina", mascotas.buscar(q, especie, pagina));
        model.addAttribute("especies", mascotas.especies());
        model.addAttribute("q", q);
        model.addAttribute("especie", especie);
        return "mascotas/lista";
    }

    /** RF-16: ficha de la mascota con su historial clínico. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("mascota", mascotas.obtener(id));
        model.addAttribute("historial", mascotas.historialClinico(id));
        model.addAttribute("citas", mascotas.citas(id));
        return "mascotas/detalle";
    }
}
