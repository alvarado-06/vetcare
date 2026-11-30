package com.vetcare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.vetcare.dto.CitaForm;
import com.vetcare.entity.*;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import java.lang.reflect.Field;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pruebas de las reglas para agendar una cita (RN-01 a RN-05).
 * El reloj se fija en el miércoles 25 de noviembre de 2026 a las 10:00.
 */
@ExtendWith(MockitoExtension.class)
class CitaServiceTest {

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 11, 25, 10, 0).atZone(ZONA).toInstant(), ZONA);
    private static final LocalDate JUEVES = LocalDate.of(2026, 11, 26);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 11, 29);

    @Mock CitaRepository citas;
    @Mock MascotaRepository mascotas;
    @Mock VeterinarioRepository veterinarios;
    @Mock ServicioRepository servicios;
    @Mock UsuarioRepository usuarios;
    @Mock HistorialEstadoCitaRepository historial;
    @Mock AtencionRepository atenciones;

    private CitaService servicio;
    private Mascota mascota;
    private Veterinario veterinario;
    private Servicio consulta;

    @BeforeEach
    void preparar() throws Exception {
        servicio = new CitaService(citas, mascotas, veterinarios, servicios, usuarios, historial, atenciones, RELOJ);

        Propietario propietario = new Propietario();
        mascota = new Mascota();
        mascota.setPropietario(propietario);
        asignarId(mascota, 1);

        Usuario usuarioVet = new Usuario();
        veterinario = new Veterinario();
        veterinario.setUsuario(usuarioVet);
        asignarId(veterinario, 1);

        consulta = new Servicio();
        consulta.setDuracionMinutos((short) 30);
        asignarId(consulta, (short) 1);

        lenient().when(mascotas.findById(1)).thenReturn(Optional.of(mascota));
        lenient().when(veterinarios.findById(1)).thenReturn(Optional.of(veterinario));
        lenient().when(servicios.findById((short) 1)).thenReturn(Optional.of(consulta));
        lenient().when(usuarios.findById(2)).thenReturn(Optional.of(new Usuario()));
    }

    private CitaForm form(LocalDate fecha, LocalTime hora) {
        CitaForm f = new CitaForm();
        f.setIdMascota(1);
        f.setIdVeterinario(1);
        f.setIdServicio((short) 1);
        f.setFecha(fecha);
        f.setHora(hora);
        f.setMotivo("Revisión general");
        return f;
    }

    @Test
    @DisplayName("Válido: agenda en horario libre, queda PROGRAMADA y se registra en la bitácora")
    void agendaEnHorarioLibre() {
        when(citas.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita cita = servicio.agendar(form(JUEVES, LocalTime.of(9, 0)), 2);

        assertThat(cita.getEstado()).isEqualTo(EstadoCita.PROGRAMADA);
        assertThat(cita.getFechaHoraFin()).isEqualTo(LocalDateTime.of(JUEVES, LocalTime.of(9, 30)));
        verify(historial).save(any(HistorialEstadoCita.class));
    }

    @Test
    @DisplayName("RN-01: no se agenda en el pasado")
    void rechazaFechaPasada() {
        assertThatThrownBy(() -> servicio.agendar(form(LocalDate.of(2026, 11, 25), LocalTime.of(9, 0)), 2))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("futuras");
        verify(citas, never()).save(any());
    }

    @Test
    @DisplayName("RN-02: la clínica no atiende los domingos")
    void rechazaDomingo() {
        assertThatThrownBy(() -> servicio.agendar(form(DOMINGO, LocalTime.of(9, 0)), 2))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("lunes a sábado");
    }

    @Test
    @DisplayName("RN-02: la cita debe terminar a más tardar a las 17:00")
    void rechazaQueTermineDespuesDeLasCinco() {
        consulta.setDuracionMinutos((short) 90);
        assertThatThrownBy(() -> servicio.agendar(form(JUEVES, LocalTime.of(16, 0)), 2))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("17:00");
    }

    @Test
    @DisplayName("Error 1 (RN-03): el veterinario ya tiene una cita en ese horario")
    void rechazaTraslapeDelVeterinario() {
        when(citas.contarTraslapesVeterinario(eq(1), any(), any(), anyCollection(), isNull())).thenReturn(1L);

        assertThatThrownBy(() -> servicio.agendar(form(JUEVES, LocalTime.of(9, 0)), 2))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El veterinario ya tiene una cita en ese horario.");
        verify(citas, never()).save(any());
    }

    @Test
    @DisplayName("RN-04: una mascota no puede tener dos citas activas el mismo día")
    void rechazaSegundaCitaDeLaMascotaEnElDia() {
        when(citas.contarActivasMascotaEnDia(eq(1), any(), any(), anyCollection(), isNull())).thenReturn(1L);

        assertThatThrownBy(() -> servicio.agendar(form(JUEVES, LocalTime.of(9, 0)), 2))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("ya tiene una cita activa");
    }

    @Test
    @DisplayName("RN-05: no se agenda una mascota desactivada")
    void rechazaMascotaInactiva() {
        mascota.setActivo(false);
        assertThatThrownBy(() -> servicio.agendar(form(JUEVES, LocalTime.of(9, 0)), 2))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("desactivada");
    }

    private static void asignarId(Object entidad, Object id) throws Exception {
        Field f = entidad.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entidad, id);
    }
}
