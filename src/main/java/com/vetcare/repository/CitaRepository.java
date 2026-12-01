package com.vetcare.repository;

import com.vetcare.entity.Cita;
import com.vetcare.entity.EstadoCita;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CitaRepository extends JpaRepository<Cita, Integer> {

    /** RF-09: agenda filtrada por rango de fechas, veterinario y estado (los nulos no filtran). */
    @Query("""
           select c from Cita c
           where c.fechaHoraInicio >= :desde and c.fechaHoraInicio < :hasta
             and (:idVeterinario is null or c.veterinario.id = :idVeterinario)
             and (:estado is null or c.estado = :estado)
           """)
    Page<Cita> buscarAgenda(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
                            @Param("idVeterinario") Integer idVeterinario, @Param("estado") EstadoCita estado,
                            Pageable pageable);

    /** RN-03: citas activas del veterinario que se traslapan con el rango [inicio, fin). */
    @Query("""
           select count(c) from Cita c
           where c.veterinario.id = :idVeterinario and c.estado in :activos
             and c.fechaHoraInicio < :fin and c.fechaHoraFin > :inicio
             and (:idExcluir is null or c.id <> :idExcluir)
           """)
    long contarTraslapesVeterinario(@Param("idVeterinario") Integer idVeterinario,
                                    @Param("inicio") LocalDateTime inicio, @Param("fin") LocalDateTime fin,
                                    @Param("activos") Collection<EstadoCita> activos,
                                    @Param("idExcluir") Integer idExcluir);

    /** RN-04: citas activas de la mascota en el mismo día. */
    @Query("""
           select count(c) from Cita c
           where c.mascota.id = :idMascota and c.estado in :activos
             and c.fechaHoraInicio >= :inicioDia and c.fechaHoraInicio < :finDia
             and (:idExcluir is null or c.id <> :idExcluir)
           """)
    long contarActivasMascotaEnDia(@Param("idMascota") Integer idMascota,
                                   @Param("inicioDia") LocalDateTime inicioDia, @Param("finDia") LocalDateTime finDia,
                                   @Param("activos") Collection<EstadoCita> activos,
                                   @Param("idExcluir") Integer idExcluir);

    List<Cita> findByMascotaIdOrderByFechaHoraInicioDesc(Integer idMascota);

    // ---------- Indicadores del panel (RF-18) ----------

    @Query("""
           select c.estado, count(c) from Cita c
           where c.fechaHoraInicio >= :desde and c.fechaHoraInicio < :hasta
             and (:idVeterinario is null or c.veterinario.id = :idVeterinario)
           group by c.estado
           """)
    List<Object[]> contarPorEstado(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
                                   @Param("idVeterinario") Integer idVeterinario);

    @Query("""
           select c.servicio.nombre, count(c) from Cita c
           where c.estado <> com.vetcare.entity.EstadoCita.CANCELADA
           group by c.servicio.nombre
           order by count(c) desc, c.servicio.nombre
           """)
    List<Object[]> serviciosMasSolicitados(Pageable limite);

    @Query("""
           select c from Cita c
           where c.fechaHoraInicio >= :desde and c.fechaHoraInicio < :hasta
             and (:idVeterinario is null or c.veterinario.id = :idVeterinario)
           order by c.fechaHoraInicio
           """)
    List<Cita> citasEntre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
                          @Param("idVeterinario") Integer idVeterinario);

    long countByEstado(EstadoCita estado);

    long countByMascotaIdAndEstadoIn(Integer idMascota, Collection<EstadoCita> estados);

    long countByVeterinarioIdAndEstadoIn(Integer idVeterinario, Collection<EstadoCita> estados);

    @Query("select count(c) from Cita c where c.estado in :estados")
    long contarEnEstados(@Param("estados") Collection<EstadoCita> estados);
}
