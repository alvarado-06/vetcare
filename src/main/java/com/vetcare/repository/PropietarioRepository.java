package com.vetcare.repository;

import com.vetcare.entity.Propietario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PropietarioRepository extends JpaRepository<Propietario, Integer> {

    /** RF-07: búsqueda por identificación o nombre (texto vacío = todos). */
    @Query("""
           select p from Propietario p
           where (:texto = '' or p.identificacion like concat(:texto, '%')
                  or lower(concat(p.nombre, ' ', p.apellidos)) like lower(concat('%', :texto, '%')))
             and (:soloActivos = false or p.activo = true)
           """)
    Page<Propietario> buscar(@Param("texto") String texto, @Param("soloActivos") boolean soloActivos, Pageable pageable);

    boolean existsByIdentificacionAndIdNot(String identificacion, Integer id);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Integer id);

    long countByActivoTrue();
}
