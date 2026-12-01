package com.vetcare.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.vetcare.dto.AtencionForm;
import com.vetcare.dto.ReprogramarForm;
import com.vetcare.entity.*;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import com.vetcare.security.UsuarioAutenticado;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Transiciones de estado de la cita (Tabla 8, RN-06 a RN-10).
 * Reloj fijo: miércoles 25 de noviembre de 2026, 10:00.
 */
@ExtendWith(MockitoExtension.class)
class CitaTransicionesTest {

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 25, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);

    @Mock CitaRepository citas;
    @Mock MascotaRepository mascotas;
    @Mock VeterinarioRepository veterinarios;
    @Mock ServicioRepository servicios;
    @Mock UsuarioRepository usuarios;
    @Mock HistorialEstadoCitaRepository historial;
    @Mock AtencionRepository atenciones;

    private CitaService servicio;
    private Cita cita;
    private Veterinario vetAsignado;
    private UsuarioAutenticado sesionVetAsignado;
    private UsuarioAutenticado sesionOtroVet;

    @BeforeEach
    void preparar() throws Exception {
        servicio = new CitaService(citas, mascotas, veterinarios, servicios, usuarios, historial, atenciones, RELOJ);

        Usuario uVet = usuario(3, Rol.VETERINARIO);
        vetAsignado = new Veterinario();
        vetAsignado.setUsuario(uVet);
        id(vetAsignado, 1);
        sesionVetAsignado = new UsuarioAutenticado(uVet, 1);
        sesionOtroVet = new UsuarioAutenticado(usuario(4, Rol.VETERINARIO), 2);

        Mascota mascota = new Mascota();
        mascota.setPropietario(new Propietario());
        mascota.setPesoKg(new BigDecimal("10.00"));
        id(mascota, 7);

        cita = new Cita();
        id(cita, 50);
        cita.setMascota(mascota);
        cita.setVeterinario(vetAsignado);
        cita.setFechaHoraInicio(LocalDateTime.of(2026, 11, 26, 9, 0));
        cita.setFechaHoraFin(LocalDateTime.of(2026, 11, 26, 9, 30));

        lenient().when(citas.findById(50)).thenReturn(Optional.of(cita));
        lenient().when(usuarios.findById(anyInt())).thenAnswer(inv -> Optional.of(new Usuario()));
    }

    @Nested
    class Confirmar {
        @Test
        @DisplayName("RF-10: PROGRAMADA pasa a CONFIRMADA y queda en la bitácora")
        void confirma() {
            cita.setEstado(EstadoCita.PROGRAMADA);
            servicio.confirmar(50, 2);
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
            verify(historial).save(argThat(h -> h.getEstadoAnterior() == EstadoCita.PROGRAMADA
                    && h.getEstadoNuevo() == EstadoCita.CONFIRMADA));
        }

        @Test
        @DisplayName("RN-10: una cita CANCELADA no se puede confirmar")
        void noConfirmaCancelada() {
            cita.setEstado(EstadoCita.CANCELADA);
            assertThatThrownBy(() -> servicio.confirmar(50, 2))
                    .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("Cancelada");
            verify(historial, never()).save(any());
        }
    }

    @Nested
    class Cancelar {
        @Test
        @DisplayName("RN-06: sin un motivo de al menos 10 caracteres no se cancela")
        void motivoCorto() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            assertThatThrownBy(() -> servicio.cancelar(50, "  viaje ", 2))
                    .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("10 caracteres");
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
        }

        @Test
        @DisplayName("RF-12: con motivo válido la cita queda CANCELADA y guarda el motivo")
        void cancela() {
            cita.setEstado(EstadoCita.PROGRAMADA);
            servicio.cancelar(50, "El propietario viaja fuera del país", 2);
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.CANCELADA);
            assertThat(cita.getMotivoCancelacion()).isEqualTo("El propietario viaja fuera del país");
        }

        @Test
        @DisplayName("RN-10: una cita ATENDIDA no se puede cancelar")
        void noCancelaAtendida() {
            cita.setEstado(EstadoCita.ATENDIDA);
            assertThatThrownBy(() -> servicio.cancelar(50, "Motivo suficientemente largo", 2))
                    .isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Nested
    class Reprogramar {
        private ReprogramarForm form(int dia, int hora) {
            ReprogramarForm f = new ReprogramarForm();
            f.setFecha(LocalDate.of(2026, 11, dia));
            f.setHora(LocalTime.of(hora, 0));
            return f;
        }

        @Test
        @DisplayName("RF-11: vuelve a PROGRAMADA, conserva la duración y suma una reprogramación")
        void reprograma() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            servicio.reprogramar(50, form(27, 14), 2);
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.PROGRAMADA);
            assertThat(cita.getFechaHoraInicio()).isEqualTo(LocalDateTime.of(2026, 11, 27, 14, 0));
            assertThat(cita.getFechaHoraFin()).isEqualTo(LocalDateTime.of(2026, 11, 27, 14, 30));
            assertThat(cita.getReprogramaciones()).isEqualTo(1);
        }

        @Test
        @DisplayName("RN-07: no admite una tercera reprogramación")
        void maximoDos() {
            cita.setEstado(EstadoCita.PROGRAMADA);
            cita.setReprogramaciones(2);
            assertThatThrownBy(() -> servicio.reprogramar(50, form(27, 14), 2))
                    .isInstanceOf(ReglaNegocioException.class).hasMessageContaining("dos veces");
        }

        @Test
        @DisplayName("RN-07 y RN-03: valida choques excluyendo la propia cita")
        void validaChoqueExcluyendoseASiMisma() {
            cita.setEstado(EstadoCita.PROGRAMADA);
            when(citas.contarTraslapesVeterinario(eq(1), any(), any(), anyCollection(), eq(50))).thenReturn(1L);
            assertThatThrownBy(() -> servicio.reprogramar(50, form(27, 14), 2))
                    .hasMessage("El veterinario ya tiene una cita en ese horario.");
            assertThat(cita.getReprogramaciones()).isZero();
        }

        @Test
        @DisplayName("RN-01: no se reprograma hacia el pasado")
        void noHaciaElPasado() {
            cita.setEstado(EstadoCita.PROGRAMADA);
            assertThatThrownBy(() -> servicio.reprogramar(50, form(24, 14), 2))
                    .hasMessageContaining("futuras");
        }
    }

    @Nested
    class Inasistencia {
        @Test
        @DisplayName("RN-09: no se marca la inasistencia de una cita que todavía no ocurre")
        void citaFutura() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            assertThatThrownBy(() -> servicio.registrarInasistencia(50, 2))
                    .hasMessageContaining("ya pasó");
        }

        @Test
        @DisplayName("RF-13: una cita cuya hora ya pasó queda NO_ASISTIO")
        void citaPasada() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            cita.setFechaHoraInicio(AHORA.minusHours(2));
            cita.setFechaHoraFin(AHORA.minusHours(1));
            servicio.registrarInasistencia(50, 2);
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.NO_ASISTIO);
        }
    }

    @Nested
    class Atencion_ {
        @BeforeEach
        void hoy() {
            cita.setFechaHoraInicio(AHORA.plusHours(1));
            cita.setFechaHoraFin(AHORA.plusHours(1).plusMinutes(30));
        }

        private AtencionForm form() {
            AtencionForm f = new AtencionForm();
            f.setDiagnostico("Otitis externa leve");
            f.setPesoKg(new BigDecimal("12.40"));
            f.setTemperaturaC(new BigDecimal("38.6"));
            return f;
        }

        @Test
        @DisplayName("RF-14: el veterinario asignado inicia una cita CONFIRMADA del día")
        void inicia() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            servicio.iniciarAtencion(50, sesionVetAsignado);
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.EN_ATENCION);
        }

        @Test
        @DisplayName("Error 2 (RN-08): otro veterinario no puede iniciar la cita")
        void otroVeterinario() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            assertThatThrownBy(() -> servicio.iniciarAtencion(50, sesionOtroVet))
                    .hasMessageContaining("veterinario asignado");
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.CONFIRMADA);
        }

        @Test
        @DisplayName("RF-14: no se inicia una cita de otro día")
        void otroDia() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            cita.setFechaHoraInicio(AHORA.plusDays(1));
            assertThatThrownBy(() -> servicio.iniciarAtencion(50, sesionVetAsignado))
                    .hasMessageContaining("del día");
        }

        @Test
        @DisplayName("Error 2 (RN-08): no se registra la atención si la cita no está EN_ATENCION")
        void noEnAtencion() {
            cita.setEstado(EstadoCita.CONFIRMADA);
            assertThatThrownBy(() -> servicio.registrarAtencion(50, form(), sesionVetAsignado))
                    .hasMessageContaining("Confirmada");
            verify(atenciones, never()).save(any());
        }

        @Test
        @DisplayName("RF-15: registra la atención, actualiza el peso de la mascota y la cita queda ATENDIDA")
        void registra() {
            cita.setEstado(EstadoCita.EN_ATENCION);
            when(atenciones.findByCitaId(50)).thenReturn(Optional.empty());
            when(atenciones.save(any(Atencion.class))).thenAnswer(inv -> inv.getArgument(0));

            Atencion a = servicio.registrarAtencion(50, form(), sesionVetAsignado);

            assertThat(a.getDiagnostico()).isEqualTo("Otitis externa leve");
            assertThat(cita.getEstado()).isEqualTo(EstadoCita.ATENDIDA);
            assertThat(cita.getMascota().getPesoKg()).isEqualByComparingTo("12.40");
            ArgumentCaptor<HistorialEstadoCita> h = ArgumentCaptor.forClass(HistorialEstadoCita.class);
            verify(historial).save(h.capture());
            assertThat(h.getValue().getEstadoNuevo()).isEqualTo(EstadoCita.ATENDIDA);
        }
    }

    private static Usuario usuario(int id, String rol) throws Exception {
        Usuario u = new Usuario();
        u.setRol(new Rol(rol, rol));
        u.setNombre("N");
        u.setApellidos("A");
        u.setNombreUsuario("u" + id);
        u.setContrasenaHash("x");
        id(u, id);
        return u;
    }

    private static void id(Object entidad, Object valor) throws Exception {
        Field f = entidad.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entidad, valor);
    }
}
