package com.vetcare.dto;

import com.vetcare.entity.Cita;
import com.vetcare.entity.EstadoCita;
import java.util.List;
import java.util.Map;

/**
 * Indicadores del panel principal (RF-18). Los valores que no corresponden
 * al rol (Tabla 11) quedan en {@code null} y la vista no los muestra.
 */
public record IndicadoresPanel(
        Map<EstadoCita, Long> citasHoyPorEstado,
        long totalCitasHoy,
        List<Cita> citasDeHoy,
        Long atencionesMes,
        Long mascotasActivas,
        Long propietariosActivos,
        Double porcentajeInasistencia,
        List<ConteoServicio> serviciosMasSolicitados) {

    public record ConteoServicio(String servicio, long cantidad, int porcentajeBarra) {
    }
}
