package com.vetcare.controller;

import com.vetcare.dto.ServicioForm;
import com.vetcare.entity.Servicio;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.service.CatalogoService;
import com.vetcare.service.ServicioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Catálogo de servicios: todos consultan; solo el administrador lo modifica (Tabla 11). */
@Controller
@RequestMapping("/servicios")
public class ServicioController {

    private final ServicioService servicios;
    private final CatalogoService catalogo;

    public ServicioController(ServicioService servicios, CatalogoService catalogo) {
        this.servicios = servicios;
        this.catalogo = catalogo;
    }

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("servicios", catalogo.todosLosServicios());
        return "servicios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new ServicioForm());
        return "servicios/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Short id, Model model) {
        model.addAttribute("form", ServicioForm.desde(servicios.obtener(id)));
        return "servicios/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") ServicioForm form, BindingResult errores,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                boolean nuevo = form.getId() == null;
                Servicio s = servicios.guardar(form);
                flash.addFlashAttribute("exito", "Servicio «" + s.getNombre() + "»" + (nuevo ? " registrado." : " actualizado."));
                return "redirect:/servicios";
            } catch (ReglaNegocioException ex) {
                if (ex.getCampo() != null) {
                    errores.rejectValue(ex.getCampo(), "regla", ex.getMessage());
                }
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        return "servicios/form";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Short id, @RequestParam boolean activo, RedirectAttributes flash) {
        Servicio s = servicios.cambiarEstado(id, activo);
        flash.addFlashAttribute("exito", "Servicio «" + s.getNombre() + "»" + (activo ? " activado." : " desactivado; ya no aparece al agendar."));
        return "redirect:/servicios";
    }
}
