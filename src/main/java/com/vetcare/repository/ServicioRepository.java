package com.vetcare.repository;

import com.vetcare.entity.Servicio;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServicioRepository extends JpaRepository<Servicio, Short> {

    List<Servicio> findAllByOrderByActivoDescNombreAsc();

    /** RF-06: solo los servicios activos aparecen al agendar. */
    List<Servicio> findByActivoTrueOrderByNombre();

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Short id);
}
