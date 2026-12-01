package com.vetcare.controller;

import com.vetcare.dto.UsuarioForm;
import com.vetcare.entity.Usuario;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.security.UsuarioAutenticado;
import com.vetcare.service.CatalogoService;
import com.vetcare.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Administración de usuarios y roles (RF-03), solo para el administrador. */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarios;
    private final CatalogoService catalogo;

    public UsuarioController(UsuarioService usuarios, CatalogoService catalogo) {
        this.usuarios = usuarios;
        this.catalogo = catalogo;
    }

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("usuarios", catalogo.usuarios());
        model.addAttribute("veterinarios", catalogo.todosLosVeterinarios());
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new UsuarioForm());
        model.addAttribute("roles", usuarios.roles());
        return "usuarios/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Usuario u = usuarios.obtener(id);
        model.addAttribute("form", UsuarioForm.desde(u, usuarios.perfilVeterinario(id).orElse(null)));
        model.addAttribute("roles", usuarios.roles());
        return "usuarios/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") UsuarioForm form, BindingResult errores,
                          @AuthenticationPrincipal UsuarioAutenticado actual,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                boolean nuevo = form.getId() == null;
                Usuario u = usuarios.guardar(form, actual.getId());
                flash.addFlashAttribute("exito", "Usuario «" + u.getNombreUsuario() + "»" + (nuevo ? " creado." : " actualizado."));
                return "redirect:/usuarios";
            } catch (ReglaNegocioException ex) {
                if (ex.getCampo() != null) {
                    errores.rejectValue(ex.getCampo(), "regla", ex.getMessage());
                }
                model.addAttribute("error", ex.getMessage());
            }
        } else {
            model.addAttribute("error", "Revise los campos marcados.");
        }
        form.setContrasena(null); // nunca se devuelve la contraseña a la vista
        model.addAttribute("roles", usuarios.roles());
        return "usuarios/form";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo,
                                @AuthenticationPrincipal UsuarioAutenticado actual, RedirectAttributes flash) {
        try {
            Usuario u = usuarios.cambiarEstado(id, activo, actual.getId());
            flash.addFlashAttribute("exito", "Usuario «" + u.getNombreUsuario() + "» " + (activo ? "activado." : "desactivado; ya no puede iniciar sesión."));
        } catch (ReglaNegocioException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/usuarios";
    }
}
