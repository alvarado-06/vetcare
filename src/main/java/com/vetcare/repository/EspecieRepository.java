package com.vetcare.repository;

import com.vetcare.entity.Especie;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EspecieRepository extends JpaRepository<Especie, Short> {

    List<Especie> findAllByOrderByNombre();

    boolean existsByNombreIgnoreCase(String nombre);
}
