package com.vetcare.dto;

import com.vetcare.entity.Usuario;
import com.vetcare.entity.Veterinario;
import jakarta.validation.constraints.*;

/**
 * Datos del formulario de usuario (RF-03, RN-15). La contraseña es obligatoria al crear;
 * al editar, si se deja vacía se conserva la actual.
 */
public class UsuarioForm {

    private Integer id;

    @NotBlank(message = "El nombre de usuario es obligatorio.")
    @Pattern(regexp = "^$|^[a-z0-9._]{4,30}$",
             message = "Use de 4 a 30 letras minúsculas, números, punto o guion bajo, sin espacios.")
    private String nombreUsuario;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 60, message = "El nombre admite como máximo 60 caracteres.")
    private String nombre;

    @NotBlank(message = "Los apellidos son obligatorios.")
    @Size(max = 80, message = "Los apellidos admiten como máximo 80 caracteres.")
    private String apellidos;

    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "Escriba un correo válido.")
    @Size(max = 120, message = "El correo admite como máximo 120 caracteres.")
    private String correo;

    @NotNull(message = "Seleccione el rol.")
    private Integer idRol;

    /** RN-15: al menos 8 caracteres con letras y números (se valida en el servicio). */
    private String contrasena;

    private String codigoColegiado;
    private String especialidad;

    public static UsuarioForm desde(Usuario u, Veterinario v) {
        UsuarioForm f = new UsuarioForm();
        f.id = u.getId();
        f.nombreUsuario = u.getNombreUsuario();
        f.nombre = u.getNombre();
        f.apellidos = u.getApellidos();
        f.correo = u.getCorreo();
        f.idRol = u.getRol().getId();
        if (v != null) {
            f.codigoColegiado = v.getCodigoColegiado();
            f.especialidad = v.getEspecialidad();
        }
        return f;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombreUsuario() { return nombreUsuario; }
    public void setNombreUsuario(String v) { this.nombreUsuario = v == null ? null : v.trim().toLowerCase(); }
    public String getNombre() { return nombre; }
    public void setNombre(String v) { this.nombre = v == null ? null : v.trim(); }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String v) { this.apellidos = v == null ? null : v.trim(); }
    public String getCorreo() { return correo; }
    public void setCorreo(String v) { this.correo = v == null ? null : v.trim().toLowerCase(); }
    public Integer getIdRol() { return idRol; }
    public void setIdRol(Integer idRol) { this.idRol = idRol; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getCodigoColegiado() { return codigoColegiado; }
    public void setCodigoColegiado(String v) { this.codigoColegiado = v == null ? null : v.trim().toUpperCase(); }
    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String v) { this.especialidad = v == null ? null : v.trim(); }
}
