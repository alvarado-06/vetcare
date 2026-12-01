package com.vetcare.repository;

import com.vetcare.entity.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    List<Usuario> findAllByOrderByActivoDescNombreAsc();

    boolean existsByNombreUsuarioAndIdNot(String nombreUsuario, Integer id);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Integer id);

    /** RN-15: siempre debe existir al menos un administrador activo. */
    long countByRolNombreAndActivoTrue(String rol);
}
