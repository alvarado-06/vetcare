package com.vetcare.controller;

import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.service.EspecieService;
import java.util.function.Supplier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Catálogo de especies y razas (solo administrador). */
@Controller
@RequestMapping("/especies")
public class EspecieController {

    private final EspecieService especies;

    public EspecieController(EspecieService especies) {
        this.especies = especies;
    }

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("especies", especies.especies());
        model.addAttribute("razas", especies.razas());
        return "especies/lista";
    }

    @PostMapping
    public String agregarEspecie(@RequestParam(defaultValue = "") String nombre, RedirectAttributes flash) {
        return ejecutar(flash, () -> "Especie «" + especies.agregarEspecie(nombre).getNombre()
                + "» registrada con la raza «Mestizo».");
    }

    @PostMapping("/{id}/razas")
    public String agregarRaza(@PathVariable Short id, @RequestParam(defaultValue = "") String nombre, RedirectAttributes flash) {
        return ejecutar(flash, () -> "Raza «" + especies.agregarRaza(id, nombre).getNombre() + "» registrada.");
    }

    @PostMapping("/{id}/estado")
    public String estadoEspecie(@PathVariable Short id, @RequestParam boolean activo, RedirectAttributes flash) {
        return ejecutar(flash, () -> "Especie «" + especies.cambiarEstadoEspecie(id, activo).getNombre()
                + "» " + (activo ? "activada." : "desactivada."));
    }

    @PostMapping("/razas/{id}/estado")
    public String estadoRaza(@PathVariable Short id, @RequestParam boolean activo, RedirectAttributes flash) {
        return ejecutar(flash, () -> "Raza «" + especies.cambiarEstadoRaza(id, activo).getNombre()
                + "» " + (activo ? "activada." : "desactivada."));
    }

    private String ejecutar(RedirectAttributes flash, Supplier<String> accion) {
        try {
            flash.addFlashAttribute("exito", accion.get());
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/especies";
    }
}
