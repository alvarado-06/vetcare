package com.vetcare.controller;

import com.vetcare.dto.PropietarioForm;
import com.vetcare.entity.Propietario;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.service.MascotaService;
import com.vetcare.service.PropietarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/propietarios")
public class PropietarioController {

    private final PropietarioService propietarios;
    private final MascotaService mascotas;

    public PropietarioController(PropietarioService propietarios, MascotaService mascotas) {
        this.propietarios = propietarios;
        this.mascotas = mascotas;
    }

    @GetMapping
    public String lista(@RequestParam(defaultValue = "") String q,
                        @RequestParam(defaultValue = "false") boolean soloActivos,
                        @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("pagina", propietarios.buscar(q, soloActivos, pagina));
        model.addAttribute("q", q);
        model.addAttribute("soloActivos", soloActivos);
        return "propietarios/lista";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("propietario", propietarios.obtener(id));
        model.addAttribute("mascotas", mascotas.dePropietario(id));
        return "propietarios/detalle";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new PropietarioForm());
        return "propietarios/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("form", PropietarioForm.desde(propietarios.obtener(id)));
        return "propietarios/form";
    }

    /** RF-19: si hay errores se vuelve al formulario sin perder lo digitado. */
    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") PropietarioForm form, BindingResult errores,
                          Model model, RedirectAttributes flash) {
        if (errores.hasErrors()) {
            model.addAttribute("error", "Revise los campos marcados.");
            return "propietarios/form";
        }
        try {
            boolean nuevo = form.getId() == null;
            Propietario p = propietarios.guardar(form);
            flash.addFlashAttribute("exito", "Propietario " + p.getNombreCompleto()
                    + (nuevo ? " registrado" : " actualizado") + " correctamente.");
            return "redirect:/propietarios/" + p.getId();
        } catch (ReglaNegocioException ex) {
            if (ex.getCampo() != null) {
                errores.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            }
            model.addAttribute("error", ex.getMessage());
            return "propietarios/form";
        }
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo, RedirectAttributes flash) {
        try {
            Propietario p = propietarios.cambiarEstado(id, activo);
            flash.addFlashAttribute("exito", "Propietario " + p.getNombreCompleto()
                    + (activo ? " activado." : " desactivado."));
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/propietarios/" + id;
    }
}
