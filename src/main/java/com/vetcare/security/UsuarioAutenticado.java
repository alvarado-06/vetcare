package com.vetcare.security;

import com.vetcare.entity.Usuario;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Datos de la persona que inició sesión. Se guarda en la sesión, por eso
 * contiene solo valores simples y no la entidad JPA completa.
 */
public class UsuarioAutenticado implements UserDetails {

    private final Integer id;
    private final String nombreUsuario;
    private final String contrasenaHash;
    private final boolean activo;
    private final String rol;
    private final String rolEtiqueta;
    private final String nombreCompleto;
    private final Integer idVeterinario;

    public UsuarioAutenticado(Usuario u, Integer idVeterinario) {
        this.id = u.getId();
        this.nombreUsuario = u.getNombreUsuario();
        this.contrasenaHash = u.getContrasenaHash();
        this.activo = u.isActivo();
        this.rol = u.getRol().getNombre();
        this.rolEtiqueta = u.getRol().getEtiqueta();
        this.nombreCompleto = u.getNombreCompleto();
        this.idVeterinario = idVeterinario;
    }

    public Integer getId() { return id; }
    public String getRol() { return rol; }
    public String getRolEtiqueta() { return rolEtiqueta; }
    public String getNombreCompleto() { return nombreCompleto; }

    /** Id del perfil de veterinario, o {@code null} si el usuario no es veterinario. */
    public Integer getIdVeterinario() { return idVeterinario; }

    public boolean esVeterinario() {
        return idVeterinario != null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Override
    public String getPassword() {
        return contrasenaHash;
    }

    @Override
    public String getUsername() {
        return nombreUsuario;
    }

    /** RF-03: un usuario desactivado no puede iniciar sesión. */
    @Override
    public boolean isEnabled() {
        return activo;
    }
}
