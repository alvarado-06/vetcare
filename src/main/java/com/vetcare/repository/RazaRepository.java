package com.vetcare.repository;

import com.vetcare.entity.Raza;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RazaRepository extends JpaRepository<Raza, Short> {

    @Query("select r from Raza r order by r.especie.nombre, r.nombre")
    List<Raza> todasOrdenadas();

    @Query("select r from Raza r where r.activo = true and r.especie.activo = true order by r.especie.nombre, r.nombre")
    List<Raza> activas();

    boolean existsByEspecieIdAndNombreIgnoreCase(Short idEspecie, String nombre);

    long countByEspecieId(Short idEspecie);
}
