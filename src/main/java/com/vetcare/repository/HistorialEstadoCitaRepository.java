package com.vetcare.repository;

import com.vetcare.entity.HistorialEstadoCita;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistorialEstadoCitaRepository extends JpaRepository<HistorialEstadoCita, Integer> {

    List<HistorialEstadoCita> findByCitaIdOrderByFechaHoraAscIdAsc(Integer idCita);
}
