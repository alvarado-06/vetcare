package com.vetcare.repository;

import com.vetcare.entity.Atencion;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AtencionRepository extends JpaRepository<Atencion, Integer> {

    Optional<Atencion> findByCitaId(Integer idCita);

    /** RF-16: historial clínico de una mascota en orden cronológico (más reciente primero). */
    @Query("select a from Atencion a where a.cita.mascota.id = :idMascota order by a.cita.fechaHoraInicio desc")
    List<Atencion> historialDeMascota(@Param("idMascota") Integer idMascota);

    @Query("""
           select count(a) from Atencion a
           where a.cita.fechaHoraInicio >= :desde and a.cita.fechaHoraInicio < :hasta
             and (:idVeterinario is null or a.cita.veterinario.id = :idVeterinario)
           """)
    long contarEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
                     @Param("idVeterinario") Integer idVeterinario);
}
