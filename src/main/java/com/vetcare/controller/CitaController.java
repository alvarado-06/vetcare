package com.vetcare.controller;

import com.vetcare.dto.AtencionForm;
import com.vetcare.dto.CitaForm;
import com.vetcare.dto.ReprogramarForm;
import com.vetcare.entity.Cita;
import com.vetcare.entity.EstadoCita;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.security.UsuarioAutenticado;
import com.vetcare.service.CatalogoService;
import com.vetcare.service.CitaService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.function.Supplier;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Agenda y ciclo de vida de la cita (Tabla 8). Las reglas están en {@link CitaService}. */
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
        Cita cita = citas.detalle(id, usuario);
        model.addAttribute("cita", cita);
        model.addAttribute("bitacora", citas.bitacora(id));
        model.addAttribute("atencion", citas.atencion(id).orElse(null));
        model.addAttribute("acciones", citas.acciones(cita, usuario));
        return "citas/detalle";
    }

    // ---------------------------------------------------------------- agendar (RF-08)

    @GetMapping("/nueva")
    public String nueva(@RequestParam(required = false) Integer mascota, Model model) {
        CitaForm form = new CitaForm();
        form.setIdMascota(mascota);
        form.setFecha(LocalDate.now().plusDays(1));
        model.addAttribute("form", form);
        cargarListas(model);
        return "citas/form";
    }

    /** Si se cumplen RN-01 a RN-05 la cita queda PROGRAMADA; si no, se explica el motivo y no se guarda. */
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
                marcar(errores, ex, model);
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        cargarListas(model);
        return "citas/form";
    }

    // ---------------------------------------------------------------- transiciones simples

    @PostMapping("/{id}/confirmar")
    public String confirmar(@PathVariable Integer id, @AuthenticationPrincipal UsuarioAutenticado u, RedirectAttributes flash) {
        return ejecutar(id, flash, "Cita confirmada.", () -> citas.confirmar(id, u.getId()));
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Integer id, @RequestParam(defaultValue = "") String motivo,
                           @AuthenticationPrincipal UsuarioAutenticado u, RedirectAttributes flash) {
        flash.addFlashAttribute("motivoCancelacion", motivo);
        return ejecutar(id, flash, "Cita cancelada.", () -> citas.cancelar(id, motivo, u.getId()));
    }

    @PostMapping("/{id}/no-asistio")
    public String noAsistio(@PathVariable Integer id, @AuthenticationPrincipal UsuarioAutenticado u, RedirectAttributes flash) {
        return ejecutar(id, flash, "Se registró la inasistencia.", () -> citas.registrarInasistencia(id, u.getId()));
    }

    @PostMapping("/{id}/iniciar")
    public String iniciar(@PathVariable Integer id, @AuthenticationPrincipal UsuarioAutenticado u, RedirectAttributes flash) {
        try {
            citas.iniciarAtencion(id, u);
            flash.addFlashAttribute("exito", "Atención iniciada. Revise el historial y registre la consulta.");
            return "redirect:/citas/" + id + "/atencion";
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
            // Si la cita es de otro veterinario, tampoco puede ver su detalle: vuelve a su agenda
            return "redirect:/citas";
        }
    }

    // ---------------------------------------------------------------- reprogramar (RF-11)

    @GetMapping("/{id}/reprogramar")
    public String reprogramarForm(@PathVariable Integer id, @AuthenticationPrincipal UsuarioAutenticado u, Model model) {
        Cita cita = citas.detalle(id, u);
        ReprogramarForm form = new ReprogramarForm();
        form.setFecha(cita.getFechaHoraInicio().toLocalDate());
        form.setHora(cita.getFechaHoraInicio().toLocalTime());
        model.addAttribute("form", form);
        model.addAttribute("cita", cita);
        model.addAttribute("horas", citas.horasDisponibles());
        return "citas/reprogramar";
    }

    @PostMapping("/{id}/reprogramar")
    public String reprogramar(@PathVariable Integer id, @Valid @ModelAttribute("form") ReprogramarForm form,
                              BindingResult errores, @AuthenticationPrincipal UsuarioAutenticado u,
                              Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                citas.reprogramar(id, form, u.getId());
                flash.addFlashAttribute("exito", "Cita reprogramada. Volvió al estado Programada.");
                return "redirect:/citas/" + id;
            } catch (ReglaNegocioException ex) {
                marcar(errores, ex, model);
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        model.addAttribute("cita", citas.detalle(id, u));
        model.addAttribute("horas", citas.horasDisponibles());
        return "citas/reprogramar";
    }

    // ---------------------------------------------------------------- atención (RF-15)

    @GetMapping("/{id}/atencion")
    public String atencionForm(@PathVariable Integer id, @AuthenticationPrincipal UsuarioAutenticado u,
                               Model model, RedirectAttributes flash) {
        Cita cita = citas.detalle(id, u);
        if (cita.getEstado() != EstadoCita.EN_ATENCION) {
            flash.addFlashAttribute("error", "Para registrar la atención, la cita debe estar «En atención».");
            return "redirect:/citas/" + id;
        }
        AtencionForm form = new AtencionForm();
        form.setPesoKg(cita.getMascota().getPesoKg());
        model.addAttribute("form", form);
        cargarAtencion(cita, model);
        return "citas/atencion";
    }

    @PostMapping("/{id}/atencion")
    public String registrarAtencion(@PathVariable Integer id, @Valid @ModelAttribute("form") AtencionForm form,
                                    BindingResult errores, @AuthenticationPrincipal UsuarioAutenticado u,
                                    Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                citas.registrarAtencion(id, form, u);
                flash.addFlashAttribute("exito", "Atención registrada. La cita quedó Atendida y el expediente se actualizó.");
                return "redirect:/citas/" + id;
            } catch (ReglaNegocioException ex) {
                marcar(errores, ex, model);
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        cargarAtencion(citas.detalle(id, u), model);
        return "citas/atencion";
    }

    // ---------------------------------------------------------------- apoyo

    private String ejecutar(Integer id, RedirectAttributes flash, String mensaje, Supplier<Cita> accion) {
        try {
            accion.get();
            flash.addFlashAttribute("exito", mensaje);
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/citas/" + id;
    }

    private void marcar(BindingResult errores, ReglaNegocioException ex, Model model) {
        if (ex.getCampo() != null && errores.getFieldType(ex.getCampo()) != null) {
            errores.rejectValue(ex.getCampo(), "regla", ex.getMessage());
        }
        model.addAttribute("error", ex.getMessage());
    }

    private void cargarAtencion(Cita cita, Model model) {
        model.addAttribute("cita", cita);
        model.addAttribute("historial", catalogo.historialDeMascota(cita.getMascota().getId()));
    }

    private void cargarListas(Model model) {
        model.addAttribute("mascotas", catalogo.mascotasAgendables());
        model.addAttribute("veterinarios", catalogo.veterinariosActivos());
        model.addAttribute("servicios", catalogo.serviciosActivos());
        model.addAttribute("horas", citas.horasDisponibles());
    }
}
