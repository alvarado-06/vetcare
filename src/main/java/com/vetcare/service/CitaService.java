package com.vetcare.service;

import com.vetcare.dto.CitaForm;
import com.vetcare.entity.*;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import com.vetcare.security.UsuarioAutenticado;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proceso principal: agenda de citas (RF-08, RF-09, RF-17).
 * En este avance se implementa agendar con las reglas RN-01 a RN-05;
 * las demás transiciones de la Tabla 8 se completan en el Proyecto 3.
 */
@Service
public class CitaService {

    public static final LocalTime APERTURA = LocalTime.of(8, 0);
    public static final LocalTime CIERRE = LocalTime.of(17, 0);

    private final CitaRepository citas;
    private final MascotaRepository mascotas;
    private final VeterinarioRepository veterinarios;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;
    private final HistorialEstadoCitaRepository historial;
    private final AtencionRepository atenciones;
    private final Clock reloj;

    public CitaService(CitaRepository citas, MascotaRepository mascotas, VeterinarioRepository veterinarios,
                       ServicioRepository servicios, UsuarioRepository usuarios,
                       HistorialEstadoCitaRepository historial, AtencionRepository atenciones, Clock reloj) {
        this.citas = citas;
        this.mascotas = mascotas;
        this.veterinarios = veterinarios;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.historial = historial;
        this.atenciones = atenciones;
        this.reloj = reloj;
    }

    /** RF-09: el veterinario ve únicamente sus propias citas. */
    @Transactional(readOnly = true)
    public Page<Cita> agenda(LocalDate fecha, Integer idVeterinario, EstadoCita estado, int pagina,
                             UsuarioAutenticado usuario) {
        Integer vet = usuario.esVeterinario() ? usuario.getIdVeterinario() : idVeterinario;
        LocalDate dia = fecha == null ? LocalDate.now(reloj) : fecha;
        return citas.buscarAgenda(dia.atStartOfDay(), dia.plusDays(1).atStartOfDay(), vet, estado,
                PageRequest.of(Math.max(pagina, 0), PropietarioService.TAMANO_PAGINA, Sort.by("fechaHoraInicio")));
    }

    @Transactional(readOnly = true)
    public Cita detalle(Integer id, UsuarioAutenticado usuario) {
        Cita c = citas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cita " + id + " no existe."));
        if (usuario.esVeterinario() && !c.getVeterinario().getId().equals(usuario.getIdVeterinario())) {
            throw new AccessDeniedException("La cita pertenece a otro veterinario.");
        }
        return c;
    }

    @Transactional(readOnly = true)
    public List<HistorialEstadoCita> bitacora(Integer idCita) {
        return historial.findByCitaIdOrderByFechaHoraAscIdAsc(idCita);
    }

    @Transactional(readOnly = true)
    public Optional<Atencion> atencion(Integer idCita) {
        return atenciones.findByCitaId(idCita);
    }

    /** Horas de inicio válidas: cada 30 minutos desde las 8:00 hasta las 16:30 (RN-02). */
    public List<LocalTime> horasDisponibles() {
        List<LocalTime> horas = new ArrayList<>();
        for (LocalTime h = APERTURA; h.isBefore(CIERRE); h = h.plusMinutes(30)) {
            horas.add(h);
        }
        return horas;
    }

    /**
     * RF-08: agenda una cita en estado PROGRAMADA si cumple RN-01 a RN-05 y deja
     * el primer registro en la bitácora. Todo ocurre en una sola transacción (RNF-07).
     */
    @Transactional
    public Cita agendar(CitaForm form, Integer idUsuario) {
        Mascota mascota = mascotas.findById(form.getIdMascota())
                .orElseThrow(() -> new ReglaNegocioException("idMascota", "La mascota seleccionada no existe."));
        Veterinario veterinario = veterinarios.findById(form.getIdVeterinario())
                .orElseThrow(() -> new ReglaNegocioException("idVeterinario", "El veterinario seleccionado no existe."));
        Servicio servicio = servicios.findById(form.getIdServicio())
                .orElseThrow(() -> new ReglaNegocioException("idServicio", "El servicio seleccionado no existe."));
        Usuario registra = usuarios.findById(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));

        // RN-05: solo registros activos
        if (!mascota.isActivo()) {
            throw new ReglaNegocioException("idMascota", "La mascota está desactivada.");
        }
        if (!mascota.getPropietario().isActivo()) {
            throw new ReglaNegocioException("idMascota", "El propietario de la mascota está desactivado.");
        }
        if (!veterinario.isActivo()) {
            throw new ReglaNegocioException("idVeterinario", "El veterinario está desactivado.");
        }
        if (!servicio.isActivo()) {
            throw new ReglaNegocioException("idServicio", "El servicio no está disponible.");
        }

        LocalDateTime inicio = LocalDateTime.of(form.getFecha(), form.getHora());
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());
        validarHorario(inicio, fin);

        // RN-03: sin traslapes en la agenda del veterinario
        if (citas.contarTraslapesVeterinario(veterinario.getId(), inicio, fin, EstadoCita.ACTIVOS, null) > 0) {
            throw new ReglaNegocioException("hora", "El veterinario ya tiene una cita en ese horario.");
        }
        // RN-04: una sola cita activa por mascota y día
        LocalDateTime inicioDia = form.getFecha().atStartOfDay();
        if (citas.contarActivasMascotaEnDia(mascota.getId(), inicioDia, inicioDia.plusDays(1),
                EstadoCita.ACTIVOS, null) > 0) {
            throw new ReglaNegocioException("idMascota", "La mascota ya tiene una cita activa ese día.");
        }

        Cita cita = new Cita();
        cita.setMascota(mascota);
        cita.setVeterinario(veterinario);
        cita.setServicio(servicio);
        cita.setUsuarioRegistro(registra);
        cita.setFechaHoraInicio(inicio);
        cita.setFechaHoraFin(fin);
        cita.setMotivo(form.getMotivo());
        cita.setEstado(EstadoCita.PROGRAMADA);
        cita = citas.save(cita);

        historial.save(new HistorialEstadoCita(cita, registra, null, EstadoCita.PROGRAMADA,
                LocalDateTime.now(reloj), "Cita agendada"));
        return cita;
    }

    /** RN-01 y RN-02. */
    void validarHorario(LocalDateTime inicio, LocalDateTime fin) {
        if (!inicio.isAfter(LocalDateTime.now(reloj))) {
            throw new ReglaNegocioException("fecha", "La cita debe agendarse para una fecha y hora futuras.");
        }
        if (inicio.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new ReglaNegocioException("fecha", "La clínica atiende de lunes a sábado.");
        }
        LocalTime hora = inicio.toLocalTime();
        if (hora.getMinute() % 30 != 0 || hora.getSecond() != 0) {
            throw new ReglaNegocioException("hora", "Las citas inician en intervalos de 30 minutos.");
        }
        if (hora.isBefore(APERTURA) || fin.toLocalTime().isAfter(CIERRE) || !fin.toLocalDate().equals(inicio.toLocalDate())) {
            throw new ReglaNegocioException("hora", "Con la duración del servicio, la cita debe terminar a más tardar a las 17:00.");
        }
    }
}
