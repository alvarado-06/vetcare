package com.vetcare.controller;

import com.vetcare.dto.CitaForm;
import com.vetcare.entity.Cita;
import com.vetcare.entity.EstadoCita;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.security.UsuarioAutenticado;
import com.vetcare.service.CatalogoService;
import com.vetcare.service.CitaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/citas")
public class CitaController {

    private final CitaService citas;
    private final CatalogoService catalogo;

    public CitaController(CitaService citas, CatalogoService catalogo) {
        this.citas = citas;
        this.catalogo = catalogo;
    }

    /** RF-09: agenda del día con filtros por veterinario y estado. */
    @GetMapping
    public String agenda(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         @RequestParam(required = false) Integer veterinario,
                         @RequestParam(required = false) EstadoCita estado,
                         @RequestParam(defaultValue = "0") int pagina,
                         @AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        LocalDate dia = fecha == null ? LocalDate.now() : fecha;
        model.addAttribute("pagina", citas.agenda(dia, veterinario, estado, pagina, usuario));
        model.addAttribute("fecha", dia);
        model.addAttribute("veterinario", veterinario);
        model.addAttribute("estado", estado);
        model.addAttribute("estados", EstadoCita.values());
        model.addAttribute("veterinarios", catalogo.todosLosVeterinarios());
        return "citas/lista";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, @AuthenticationPrincipal UsuarioAutenticado usuario, Model model) {
        model.addAttribute("cita", citas.detalle(id, usuario));
        model.addAttribute("bitacora", citas.bitacora(id));
        model.addAttribute("atencion", citas.atencion(id).orElse(null));
        return "citas/detalle";
    }

    @GetMapping("/nueva")
    public String nueva(@RequestParam(required = false) Integer mascota, Model model) {
        CitaForm form = new CitaForm();
        form.setIdMascota(mascota);
        form.setFecha(LocalDate.now().plusDays(1));
        model.addAttribute("form", form);
        cargarListas(model);
        return "citas/form";
    }

    /** RF-08: si se cumplen RN-01 a RN-05 la cita queda PROGRAMADA; si no, se explica el motivo y no se guarda. */
    @PostMapping("/nueva")
    public String agendar(@Valid @ModelAttribute("form") CitaForm form, BindingResult errores,
                          @AuthenticationPrincipal UsuarioAutenticado usuario,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Cita cita = citas.agendar(form, usuario.getId());
                flash.addFlashAttribute("exito", "Cita agendada para " + cita.getMascota().getNombre()
                        + ". Quedó en estado Programada.");
                return "redirect:/citas/" + cita.getId();
            } catch (ReglaNegocioException ex) {
                if (ex.getCampo() != null) {
                    errores.rejectValue(ex.getCampo(), "regla", ex.getMessage());
                }
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        cargarListas(model);
        return "citas/form";
    }

    private void cargarListas(Model model) {
        model.addAttribute("mascotas", catalogo.mascotasAgendables());
        model.addAttribute("veterinarios", catalogo.veterinariosActivos());
        model.addAttribute("servicios", catalogo.serviciosActivos());
        model.addAttribute("horas", citas.horasDisponibles());
    }
}
