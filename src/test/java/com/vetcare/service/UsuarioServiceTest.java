package com.vetcare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.vetcare.dto.UsuarioForm;
import com.vetcare.entity.Rol;
import com.vetcare.entity.Usuario;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import java.lang.reflect.Field;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Reglas de administración de usuarios (RF-03, RN-15). */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarios;
    @Mock RolRepository roles;
    @Mock VeterinarioRepository veterinarios;
    @Mock CitaRepository citas;

    private UsuarioService servicio;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private Usuario admin;

    @BeforeEach
    void preparar() throws Exception {
        servicio = new UsuarioService(usuarios, roles, veterinarios, citas, encoder);
        admin = new Usuario();
        admin.setRol(new Rol(Rol.ADMINISTRADOR, "x"));
        id(admin, 1);
        lenient().when(usuarios.findById(1)).thenReturn(Optional.of(admin));
        lenient().when(roles.findById(2)).thenReturn(Optional.of(new Rol(Rol.RECEPCIONISTA, "x")));
    }

    private UsuarioForm form(String clave) {
        UsuarioForm f = new UsuarioForm();
        f.setNombreUsuario("cmora");
        f.setNombre("Carla");
        f.setApellidos("Mora");
        f.setCorreo("cmora@huellitas.example");
        f.setIdRol(2);
        f.setContrasena(clave);
        return f;
    }

    @Test
    @DisplayName("RN-15: la contraseña debe tener al menos 8 caracteres con letras y números")
    void contrasenaDebil() {
        assertThatThrownBy(() -> servicio.guardar(form("solamenteletras"), 1))
                .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("letras y números");
        assertThatThrownBy(() -> servicio.guardar(form("abc12"), 1))
                .isInstanceOf(ReglaNegocioException.class);
        verify(usuarios, never()).save(any());
    }

    @Test
    @DisplayName("RF-03: el usuario nuevo se guarda con la contraseña cifrada con BCrypt")
    void creaConBcrypt() {
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        Usuario u = servicio.guardar(form("Clave2026"), 1);
        assertThat(u.getContrasenaHash()).startsWith("$2a$").isNotEqualTo("Clave2026");
        assertThat(encoder.matches("Clave2026", u.getContrasenaHash())).isTrue();
    }

    @Test
    @DisplayName("RN-15: el nombre de usuario es único")
    void usuarioRepetido() {
        when(usuarios.existsByNombreUsuarioAndIdNot("cmora", 0)).thenReturn(true);
        assertThatThrownBy(() -> servicio.guardar(form("Clave2026"), 1))
                .hasMessageContaining("ya está en uso");
    }

    @Test
    @DisplayName("RN-15: un usuario no puede desactivarse a sí mismo")
    void noSeDesactivaASiMismo() {
        assertThatThrownBy(() -> servicio.cambiarEstado(1, false, 1))
                .hasMessageContaining("propia cuenta");
        assertThat(admin.isActivo()).isTrue();
    }

    @Test
    @DisplayName("RN-15: siempre debe quedar al menos un administrador activo")
    void ultimoAdministrador() {
        when(usuarios.countByRolNombreAndActivoTrue(Rol.ADMINISTRADOR)).thenReturn(1L);
        assertThatThrownBy(() -> servicio.cambiarEstado(1, false, 99))
                .hasMessageContaining("al menos un administrador");
    }

    private static void id(Object entidad, Object valor) throws Exception {
        Field f = entidad.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entidad, valor);
    }
}
