package com.vetcare.service;

import com.vetcare.dto.AtencionForm;
import com.vetcare.dto.CitaForm;
import com.vetcare.dto.ReprogramarForm;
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
 * Proceso principal: ciclo de vida de la cita (Tabla 8, RF-08 a RF-17, RN-01 a RN-10).
 * Cada cambio de estado ocurre en una transacción y deja un registro en la bitácora.
 */
@Service
public class CitaService {

    public static final LocalTime APERTURA = LocalTime.of(8, 0);
    public static final LocalTime CIERRE = LocalTime.of(17, 0);
    public static final int MAX_REPROGRAMACIONES = 2;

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

    // =====================================================================
    // Consultas
    // =====================================================================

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
        Cita c = cargar(id);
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

    /** Acciones que la vista puede ofrecer para esta cita y este usuario (Tabla 8). */
    public AccionesCita acciones(Cita c, UsuarioAutenticado u) {
        boolean recepcion = !u.esVeterinario();
        boolean pendiente = c.getEstado() == EstadoCita.PROGRAMADA || c.getEstado() == EstadoCita.CONFIRMADA;
        boolean yaPaso = c.getFechaHoraInicio().isBefore(LocalDateTime.now(reloj));
        boolean esSuVet = u.esVeterinario() && c.getVeterinario().getId().equals(u.getIdVeterinario());
        boolean esHoy = c.getFechaHoraInicio().toLocalDate().equals(LocalDate.now(reloj));
        return new AccionesCita(
                recepcion && c.getEstado() == EstadoCita.PROGRAMADA,
                recepcion && pendiente && c.getReprogramaciones() < MAX_REPROGRAMACIONES,
                recepcion && pendiente,
                recepcion && pendiente && yaPaso,
                esSuVet && c.getEstado() == EstadoCita.CONFIRMADA && esHoy,
                esSuVet && c.getEstado() == EstadoCita.EN_ATENCION);
    }

    public record AccionesCita(boolean confirmar, boolean reprogramar, boolean cancelar,
                               boolean noAsistio, boolean iniciar, boolean registrarAtencion) {
        public boolean alguna() {
            return confirmar || reprogramar || cancelar || noAsistio || iniciar || registrarAtencion;
        }
    }

    // =====================================================================
    // Transiciones de la Tabla 8
    // =====================================================================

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
        Usuario registra = usuario(idUsuario);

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
        validarAgenda(veterinario.getId(), mascota.getId(), inicio, fin, null);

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

        registrar(cita, registra, null, EstadoCita.PROGRAMADA, "Cita agendada");
        return cita;
    }

    /** RF-10: PROGRAMADA → CONFIRMADA. */
    @Transactional
    public Cita confirmar(Integer idCita, Integer idUsuario) {
        Cita c = cargar(idCita);
        exigirEstado(c, "confirmar", EstadoCita.PROGRAMADA);
        cambiar(c, EstadoCita.CONFIRMADA, usuario(idUsuario), "El propietario confirmó la asistencia");
        return c;
    }

    /** RF-11 y RN-07: nueva fecha u hora; la cita vuelve a PROGRAMADA y se validan otra vez RN-01 a RN-04. */
    @Transactional
    public Cita reprogramar(Integer idCita, ReprogramarForm form, Integer idUsuario) {
        Cita c = cargar(idCita);
        exigirEstado(c, "reprogramar", EstadoCita.PROGRAMADA, EstadoCita.CONFIRMADA);
        if (c.getReprogramaciones() >= MAX_REPROGRAMACIONES) {
            throw new ReglaNegocioException("La cita ya se reprogramó dos veces; cancélela y agende una nueva (RN-07).");
        }
        LocalDateTime anteriorInicio = c.getFechaHoraInicio();
        LocalDateTime inicio = LocalDateTime.of(form.getFecha(), form.getHora());
        long duracion = Duration.between(c.getFechaHoraInicio(), c.getFechaHoraFin()).toMinutes();
        LocalDateTime fin = inicio.plusMinutes(duracion);
        if (inicio.equals(anteriorInicio)) {
            throw new ReglaNegocioException("hora", "Elija una fecha u hora distinta de la actual.");
        }
        validarAgenda(c.getVeterinario().getId(), c.getMascota().getId(), inicio, fin, c.getId());

        c.setFechaHoraInicio(inicio);
        c.setFechaHoraFin(fin);
        c.setReprogramaciones(c.getReprogramaciones() + 1);
        String comentario = "Reprogramada desde " + anteriorInicio.toLocalDate() + " " + anteriorInicio.toLocalTime()
                + (form.getComentario() == null || form.getComentario().isBlank() ? "" : ". " + form.getComentario());
        cambiar(c, EstadoCita.PROGRAMADA, usuario(idUsuario), recortar(comentario));
        return c;
    }

    /** RF-12 y RN-06: cancelar con un motivo de al menos 10 caracteres. */
    @Transactional
    public Cita cancelar(Integer idCita, String motivo, Integer idUsuario) {
        Cita c = cargar(idCita);
        exigirEstado(c, "cancelar", EstadoCita.PROGRAMADA, EstadoCita.CONFIRMADA);
        String m = motivo == null ? "" : motivo.trim();
        if (m.length() < 10) {
            throw new ReglaNegocioException("motivo", "El motivo de la cancelación debe tener al menos 10 caracteres.");
        }
        c.setMotivoCancelacion(recortar(m));
        cambiar(c, EstadoCita.CANCELADA, usuario(idUsuario), recortar(m));
        return c;
    }

    /** RF-13 y RN-09: solo si la hora de inicio ya pasó. */
    @Transactional
    public Cita registrarInasistencia(Integer idCita, Integer idUsuario) {
        Cita c = cargar(idCita);
        exigirEstado(c, "marcar como no asistida", EstadoCita.PROGRAMADA, EstadoCita.CONFIRMADA);
        if (!c.getFechaHoraInicio().isBefore(LocalDateTime.now(reloj))) {
            throw new ReglaNegocioException("La inasistencia solo se registra cuando la hora de la cita ya pasó (RN-09).");
        }
        cambiar(c, EstadoCita.NO_ASISTIO, usuario(idUsuario), "El cliente no se presentó");
        return c;
    }

    /** RF-14: el veterinario asignado inicia una cita CONFIRMADA del día. */
    @Transactional
    public Cita iniciarAtencion(Integer idCita, UsuarioAutenticado vet) {
        Cita c = cargar(idCita);
        exigirVeterinarioAsignado(c, vet);
        exigirEstado(c, "iniciar", EstadoCita.CONFIRMADA);
        if (!c.getFechaHoraInicio().toLocalDate().equals(LocalDate.now(reloj))) {
            throw new ReglaNegocioException("Solo se puede iniciar la atención de una cita del día.");
        }
        cambiar(c, EstadoCita.EN_ATENCION, usuario(vet.getId()), "Inicio de la consulta");
        return c;
    }

    /**
     * RF-15 y RN-08: registra la atención de una cita EN_ATENCION del veterinario asignado,
     * actualiza el peso de la mascota y deja la cita ATENDIDA, todo en la misma transacción.
     */
    @Transactional
    public Atencion registrarAtencion(Integer idCita, AtencionForm form, UsuarioAutenticado vet) {
        Cita c = cargar(idCita);
        exigirVeterinarioAsignado(c, vet);
        exigirEstado(c, "registrar la atención de", EstadoCita.EN_ATENCION);
        if (form.getDiagnostico() == null || form.getDiagnostico().isBlank()) {
            throw new ReglaNegocioException("diagnostico", "El diagnóstico es obligatorio.");
        }
        if (atenciones.findByCitaId(idCita).isPresent()) {
            throw new ReglaNegocioException("Esta cita ya tiene una atención registrada.");
        }
        if (form.getFechaProximoControl() != null
                && !form.getFechaProximoControl().isAfter(c.getFechaHoraInicio().toLocalDate())) {
            throw new ReglaNegocioException("fechaProximoControl", "El próximo control debe ser posterior a la fecha de la cita.");
        }

        Atencion a = new Atencion();
        a.setCita(c);
        a.setDiagnostico(form.getDiagnostico());
        a.setTratamiento(form.getTratamiento());
        a.setPesoKg(form.getPesoKg());
        a.setTemperaturaC(form.getTemperaturaC());
        a.setObservaciones(form.getObservaciones());
        a.setFechaProximoControl(form.getFechaProximoControl());
        a = atenciones.save(a);

        c.getMascota().setPesoKg(form.getPesoKg());
        cambiar(c, EstadoCita.ATENDIDA, usuario(vet.getId()), "Atención registrada");
        return a;
    }

    // =====================================================================
    // Reglas compartidas
    // =====================================================================

    /** RN-01 a RN-04 para agendar o reprogramar. */
    void validarAgenda(Integer idVeterinario, Integer idMascota, LocalDateTime inicio, LocalDateTime fin, Integer idExcluir) {
        validarHorario(inicio, fin);
        // RN-03: sin traslapes en la agenda del veterinario
        if (citas.contarTraslapesVeterinario(idVeterinario, inicio, fin, EstadoCita.ACTIVOS, idExcluir) > 0) {
            throw new ReglaNegocioException("hora", "El veterinario ya tiene una cita en ese horario.");
        }
        // RN-04: una sola cita activa por mascota y día
        LocalDateTime inicioDia = inicio.toLocalDate().atStartOfDay();
        if (citas.contarActivasMascotaEnDia(idMascota, inicioDia, inicioDia.plusDays(1), EstadoCita.ACTIVOS, idExcluir) > 0) {
            throw new ReglaNegocioException("idMascota", "La mascota ya tiene una cita activa ese día.");
        }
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

    /** RN-10: solo se permiten las transiciones de la Tabla 8. */
    private void exigirEstado(Cita c, String accion, EstadoCita... permitidos) {
        for (EstadoCita e : permitidos) {
            if (c.getEstado() == e) {
                return;
            }
        }
        throw new ReglaNegocioException("No se puede " + accion + " una cita en estado «"
                + c.getEstado().getEtiqueta() + "».");
    }

    /** RN-08: solo el veterinario asignado inicia y registra la atención. */
    private void exigirVeterinarioAsignado(Cita c, UsuarioAutenticado u) {
        if (!u.esVeterinario() || !c.getVeterinario().getId().equals(u.getIdVeterinario())) {
            throw new ReglaNegocioException("Solo el veterinario asignado a la cita puede atenderla.");
        }
    }

    private void cambiar(Cita c, EstadoCita nuevo, Usuario quien, String comentario) {
        EstadoCita anterior = c.getEstado();
        c.setEstado(nuevo);
        registrar(c, quien, anterior, nuevo, comentario);
    }

    private void registrar(Cita c, Usuario quien, EstadoCita anterior, EstadoCita nuevo, String comentario) {
        historial.save(new HistorialEstadoCita(c, quien, anterior, nuevo, LocalDateTime.now(reloj), comentario));
    }

    private Cita cargar(Integer id) {
        return citas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("La cita " + id + " no existe."));
    }

    private Usuario usuario(Integer id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));
    }

    private static String recortar(String s) {
        return s.length() <= 200 ? s : s.substring(0, 200);
    }
}
