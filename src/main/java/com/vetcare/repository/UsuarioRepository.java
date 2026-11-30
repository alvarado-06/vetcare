package com.vetcare.repository;

import com.vetcare.entity.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    List<Usuario> findAllByOrderByActivoDescNombreAsc();
}
