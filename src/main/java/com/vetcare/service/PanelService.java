package com.vetcare.service;

import com.vetcare.dto.IndicadoresPanel;
import com.vetcare.dto.IndicadoresPanel.ConteoServicio;
import com.vetcare.entity.EstadoCita;
import com.vetcare.entity.Rol;
import com.vetcare.repository.AtencionRepository;
import com.vetcare.repository.CitaRepository;
import com.vetcare.repository.MascotaRepository;
import com.vetcare.repository.PropietarioRepository;
import com.vetcare.security.UsuarioAutenticado;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Indicadores del panel principal (RF-18), calculados directamente con consultas a la base de datos.
 * Administrador: panel completo. Recepcionista: resumen del día. Veterinario: resumen de su día (Tabla 11).
 */
@Service
public class PanelService {

    private final CitaRepository citas;
    private final AtencionRepository atenciones;
    private final MascotaRepository mascotas;
    private final PropietarioRepository propietarios;
    private final Clock reloj;

    public PanelService(CitaRepository citas, AtencionRepository atenciones, MascotaRepository mascotas,
                        PropietarioRepository propietarios, Clock reloj) {
        this.citas = citas;
        this.atenciones = atenciones;
        this.mascotas = mascotas;
        this.propietarios = propietarios;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public IndicadoresPanel indicadores(UsuarioAutenticado usuario) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDateTime inicioHoy = hoy.atStartOfDay();
        LocalDateTime finHoy = inicioHoy.plusDays(1);
        Integer vet = usuario.esVeterinario() ? usuario.getIdVeterinario() : null;

        Map<EstadoCita, Long> porEstado = new EnumMap<>(EstadoCita.class);
        for (EstadoCita e : EstadoCita.values()) {
            porEstado.put(e, 0L);
        }
        long total = 0;
        for (Object[] fila : citas.contarPorEstado(inicioHoy, finHoy, vet)) {
            porEstado.put((EstadoCita) fila[0], (Long) fila[1]);
            total += (Long) fila[1];
        }
        var citasHoy = citas.citasEntre(inicioHoy, finHoy, vet);

        if (!Rol.ADMINISTRADOR.equals(usuario.getRol())) {
            Long atencionesMes = vet == null ? null : atencionesDelMes(hoy, vet);
            return new IndicadoresPanel(porEstado, total, citasHoy, atencionesMes, null, null, null, null);
        }

        long atendidas = citas.countByEstado(EstadoCita.ATENDIDA);
        long noAsistio = citas.countByEstado(EstadoCita.NO_ASISTIO);
        Double inasistencia = (atendidas + noAsistio) == 0 ? 0.0
                : Math.round(1000.0 * noAsistio / (atendidas + noAsistio)) / 10.0;

        List<Object[]> filas = citas.serviciosMasSolicitados(PageRequest.of(0, 5));
        long maximo = filas.isEmpty() ? 1 : (Long) filas.get(0)[1];
        List<ConteoServicio> top = filas.stream()
                .map(f -> new ConteoServicio((String) f[0], (Long) f[1], (int) Math.round(100.0 * (Long) f[1] / maximo)))
                .toList();

        return new IndicadoresPanel(porEstado, total, citasHoy, atencionesDelMes(hoy, null),
                mascotas.countByActivoTrue(), propietarios.countByActivoTrue(), inasistencia, top);
    }

    private long atencionesDelMes(LocalDate hoy, Integer vet) {
        LocalDateTime inicioMes = hoy.withDayOfMonth(1).atStartOfDay();
        return atenciones.contarEntre(inicioMes, inicioMes.plusMonths(1), vet);
    }
}
