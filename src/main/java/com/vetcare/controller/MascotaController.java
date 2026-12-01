package com.vetcare.controller;

import com.vetcare.dto.MascotaForm;
import com.vetcare.entity.Mascota;
import com.vetcare.entity.Raza;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.service.CatalogoService;
import com.vetcare.service.MascotaService;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/mascotas")
public class MascotaController {

    private final MascotaService mascotas;
    private final CatalogoService catalogo;

    public MascotaController(MascotaService mascotas, CatalogoService catalogo) {
        this.mascotas = mascotas;
        this.catalogo = catalogo;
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

    @GetMapping("/nueva")
    public String nueva(@RequestParam(required = false) Integer propietario, Model model) {
        MascotaForm form = new MascotaForm();
        form.setIdPropietario(propietario);
        model.addAttribute("form", form);
        cargarListas(model, null);
        return "mascotas/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Mascota m = mascotas.obtener(id);
        model.addAttribute("form", MascotaForm.desde(m));
        cargarListas(model, m.getRaza());
        return "mascotas/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") MascotaForm form, BindingResult errores,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                boolean nueva = form.getId() == null;
                Mascota m = mascotas.guardar(form);
                flash.addFlashAttribute("exito", m.getNombre() + (nueva ? " registrada" : " actualizada") + " correctamente.");
                return "redirect:/mascotas/" + m.getId();
            } catch (ReglaNegocioException ex) {
                if (ex.getCampo() != null) {
                    errores.rejectValue(ex.getCampo(), "regla", ex.getMessage());
                }
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        cargarListas(model, form.getId() == null ? null : mascotas.obtener(form.getId()).getRaza());
        return "mascotas/form";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo, RedirectAttributes flash) {
        try {
            Mascota m = mascotas.cambiarEstado(id, activo);
            flash.addFlashAttribute("exito", m.getNombre() + (activo ? " activada." : " desactivada."));
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/mascotas/" + id;
    }

    /** Razas activas; al editar se incluye la raza actual aunque esté desactivada. */
    private void cargarListas(Model model, Raza actual) {
        List<Raza> razas = new ArrayList<>(catalogo.razasActivas());
        if (actual != null && razas.stream().noneMatch(r -> r.getId().equals(actual.getId()))) {
            razas.add(0, actual);
        }
        model.addAttribute("razas", razas);
        model.addAttribute("propietarios", catalogo.propietarios());
    }
}
