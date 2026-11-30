package com.vetcare.security;

import com.vetcare.entity.Veterinario;
import com.vetcare.repository.UsuarioRepository;
import com.vetcare.repository.VeterinarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Busca a la persona usuaria en MySQL por su nombre de usuario (RF-01). */
@Service
public class DetallesUsuarioService implements UserDetailsService {

    private final UsuarioRepository usuarios;
    private final VeterinarioRepository veterinarios;

    public DetallesUsuarioService(UsuarioRepository usuarios, VeterinarioRepository veterinarios) {
        this.usuarios = usuarios;
        this.veterinarios = veterinarios;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String nombreUsuario) {
        var usuario = usuarios.findByNombreUsuario(nombreUsuario.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        Integer idVeterinario = veterinarios.findByUsuarioId(usuario.getId())
                .map(Veterinario::getId)
                .orElse(null);
        return new UsuarioAutenticado(usuario, idVeterinario);
    }
}
