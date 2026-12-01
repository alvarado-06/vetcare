package com.vetcare.repository;

import com.vetcare.entity.Veterinario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface VeterinarioRepository extends JpaRepository<Veterinario, Integer> {

    Optional<Veterinario> findByUsuarioId(Integer idUsuario);

    @Query("select v from Veterinario v where v.usuario.activo = true order by v.usuario.nombre")
    List<Veterinario> findActivos();

    boolean existsByCodigoColegiadoIgnoreCaseAndUsuarioIdNot(String codigo, Integer idUsuario);
}
