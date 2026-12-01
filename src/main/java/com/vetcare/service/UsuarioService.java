package com.vetcare.service;

import com.vetcare.dto.UsuarioForm;
import com.vetcare.entity.*;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import java.util.List;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Administración de usuarios y roles (RF-03, RN-15). */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final VeterinarioRepository veterinarios;
    private final CitaRepository citas;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, VeterinarioRepository veterinarios,
                          CitaRepository citas, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.veterinarios = veterinarios;
        this.citas = citas;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Integer id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El usuario " + id + " no existe."));
    }

    @Transactional(readOnly = true)
    public Optional<Veterinario> perfilVeterinario(Integer idUsuario) {
        return veterinarios.findByUsuarioId(idUsuario);
    }

    @Transactional(readOnly = true)
    public List<Rol> roles() {
        return roles.findAllByOrderById();
    }

    /**
     * RN-15: nombre de usuario y correo únicos; contraseña de al menos 8 caracteres con letras y números,
     * guardada con BCrypt. Para el rol Veterinario se exigen el código de colegiado y la especialidad.
     */
    @Transactional
    public Usuario guardar(UsuarioForm form, Integer idActual) {
        boolean nuevo = form.getId() == null;
        int id = nuevo ? 0 : form.getId();
        if (usuarios.existsByNombreUsuarioAndIdNot(form.getNombreUsuario(), id)) {
            throw new ReglaNegocioException("nombreUsuario", "Ese nombre de usuario ya está en uso.");
        }
        if (usuarios.existsByCorreoIgnoreCaseAndIdNot(form.getCorreo(), id)) {
            throw new ReglaNegocioException("correo", "Ese correo ya pertenece a otro usuario.");
        }
        Rol rol = roles.findById(form.getIdRol())
                .orElseThrow(() -> new ReglaNegocioException("idRol", "El rol seleccionado no existe."));
        String clave = form.getContrasena() == null ? "" : form.getContrasena();
        if (nuevo || !clave.isEmpty()) {
            validarContrasena(clave);
        }

        Usuario u = nuevo ? new Usuario() : obtener(form.getId());
        boolean eraAdmin = !nuevo && Rol.ADMINISTRADOR.equals(u.getRol().getNombre());
        if (eraAdmin && !Rol.ADMINISTRADOR.equals(rol.getNombre()) && u.isActivo()
                && usuarios.countByRolNombreAndActivoTrue(Rol.ADMINISTRADOR) <= 1) {
            throw new ReglaNegocioException("idRol", "Debe existir al menos un administrador activo (RN-15).");
        }
        if (!nuevo && u.getId().equals(idActual) && !rol.getNombre().equals(u.getRol().getNombre())) {
            throw new ReglaNegocioException("idRol", "No puede cambiar su propio rol.");
        }
        Optional<Veterinario> perfil = nuevo ? Optional.empty() : veterinarios.findByUsuarioId(u.getId());
        boolean esVet = Rol.VETERINARIO.equals(rol.getNombre());
        if (!esVet && perfil.isPresent()) {
            throw new ReglaNegocioException("idRol",
                    "Este usuario tiene un perfil de veterinario con citas asociadas; no se puede cambiar de rol. Desactívelo y cree otro usuario.");
        }
        if (esVet) {
            if (form.getCodigoColegiado() == null || !form.getCodigoColegiado().matches("^[A-Z0-9-]{3,15}$")) {
                throw new ReglaNegocioException("codigoColegiado", "Indique el código de colegiado (3 a 15 letras, números o guiones).");
            }
            if (form.getEspecialidad() == null || form.getEspecialidad().isBlank() || form.getEspecialidad().length() > 60) {
                throw new ReglaNegocioException("especialidad", "Indique la especialidad (máximo 60 caracteres).");
            }
            if (veterinarios.existsByCodigoColegiadoIgnoreCaseAndUsuarioIdNot(form.getCodigoColegiado(), id)) {
                throw new ReglaNegocioException("codigoColegiado", "Ese código de colegiado ya está registrado.");
            }
        }

        u.setRol(rol);
        u.setNombreUsuario(form.getNombreUsuario());
        u.setNombre(form.getNombre());
        u.setApellidos(form.getApellidos());
        u.setCorreo(form.getCorreo());
        if (!clave.isEmpty()) {
            u.setContrasenaHash(encoder.encode(clave));
        }
        u = usuarios.save(u);

        if (esVet) {
            Veterinario v = perfil.orElseGet(Veterinario::new);
            v.setUsuario(u);
            v.setCodigoColegiado(form.getCodigoColegiado());
            v.setEspecialidad(form.getEspecialidad());
            veterinarios.save(v);
        }
        return u;
    }

    /** RN-15: un usuario no puede desactivarse a sí mismo y siempre debe quedar un administrador activo. */
    @Transactional
    public Usuario cambiarEstado(Integer id, boolean activo, Integer idActual) {
        Usuario u = obtener(id);
        if (!activo) {
            if (u.getId().equals(idActual)) {
                throw new ReglaNegocioException("No puede desactivar su propia cuenta.");
            }
            if (Rol.ADMINISTRADOR.equals(u.getRol().getNombre())
                    && usuarios.countByRolNombreAndActivoTrue(Rol.ADMINISTRADOR) <= 1) {
                throw new ReglaNegocioException("Debe existir al menos un administrador activo.");
            }
            Optional<Veterinario> v = veterinarios.findByUsuarioId(id);
            if (v.isPresent() && citas.countByVeterinarioIdAndEstadoIn(v.get().getId(), EstadoCita.ACTIVOS) > 0) {
                throw new ReglaNegocioException(u.getNombreCompleto()
                        + " tiene citas pendientes. Reprográmelas o cancélelas antes de desactivarlo.");
            }
        }
        u.setActivo(activo);
        return u;
    }

    static void validarContrasena(String clave) {
        if (clave.length() < 8 || !clave.matches(".*[A-Za-z].*") || !clave.matches(".*[0-9].*")) {
            throw new ReglaNegocioException("contrasena", "La contraseña debe tener al menos 8 caracteres, con letras y números.");
        }
    }
}
