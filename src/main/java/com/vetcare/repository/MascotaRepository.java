package com.vetcare.repository;

import com.vetcare.entity.Mascota;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MascotaRepository extends JpaRepository<Mascota, Integer> {

    /** RF-07: búsqueda de mascotas por nombre, especie o propietario. */
    @Query("""
           select m from Mascota m
           where (:texto = '' or lower(m.nombre) like lower(concat('%', :texto, '%'))
                  or lower(concat(m.propietario.nombre, ' ', m.propietario.apellidos)) like lower(concat('%', :texto, '%')))
             and (:idEspecie is null or m.raza.especie.id = :idEspecie)
           """)
    Page<Mascota> buscar(@Param("texto") String texto, @Param("idEspecie") Short idEspecie, Pageable pageable);

    List<Mascota> findByPropietarioIdOrderByNombre(Integer idPropietario);

    @Query("""
           select m from Mascota m
           where m.activo = true and m.propietario.activo = true
           order by m.nombre, m.propietario.nombre
           """)
    List<Mascota> findActivasConPropietarioActivo();

    long countByActivoTrue();

    long countByPropietarioIdAndActivoTrue(Integer idPropietario);
}
