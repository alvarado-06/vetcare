package com.vetcare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.vetcare.dto.AtencionForm;
import com.vetcare.dto.CitaForm;
import com.vetcare.entity.*;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import com.vetcare.security.UsuarioAutenticado;
import com.vetcare.service.CitaService;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

/**
 * Escenario «Válido 1» de la sección 8.4 de punta a punta, con las capas reales
 * (servicio, repositorios, Hibernate) sobre H2. Cada prueba se revierte al terminar.
 */
@SpringBootTest
@Transactional
@Import(FlujoCitaIntegracionTest.RelojFijo.class)
class FlujoCitaIntegracionTest {

    /** Miércoles 25 de noviembre de 2026, 7:00: las citas de las 9:00 son futuras y del día. */
    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojDePrueba() {
            ZoneId zona = ZoneId.systemDefault();
            return Clock.fixed(LocalDateTime.of(2026, 11, 25, 7, 0).atZone(zona).toInstant(), zona);
        }
    }

    @Autowired CitaService citas;
    @Autowired RolRepository roles;
    @Autowired UsuarioRepository usuarios;
    @Autowired VeterinarioRepository veterinarios;
    @Autowired PropietarioRepository propietarios;
    @Autowired EspecieRepository especies;
    @Autowired RazaRepository razas;
    @Autowired MascotaRepository mascotas;
    @Autowired ServicioRepository servicios;
    @Autowired HistorialEstadoCitaRepository historial;
    @Autowired AtencionRepository atenciones;

    private Usuario recepcion;
    private UsuarioAutenticado sesionVet;
    private Veterinario vet;
    private Mascota max;
    private Mascota luna;
    private Servicio consulta;

    @BeforeEach
    void datos() {
        Rol rRecep = roles.save(new Rol(Rol.RECEPCIONISTA, "Recepción"));
        Rol rVet = roles.save(new Rol(Rol.VETERINARIO, "Veterinario"));
        recepcion = usuarios.save(usuario("recepcion", rRecep));
        Usuario uVet = usuarios.save(usuario("mquesada", rVet));
        vet = new Veterinario();
        vet.setUsuario(uVet);
        vet.setCodigoColegiado("MV-1024");
        vet.setEspecialidad("Medicina general");
        vet = veterinarios.save(vet);
        sesionVet = new UsuarioAutenticado(uVet, vet.getId());

        Propietario p = new Propietario();
        p.setIdentificacion("112340567");
        p.setNombre("Andrea");
        p.setApellidos("Solano Brenes");
        p.setTelefono("88112233");
        p.setCorreo("andrea@correo.example");
        p.setDireccion("San Isidro");
        p = propietarios.save(p);

        Especie perro = new Especie();
        perro.setNombre("Perro");
        perro = especies.save(perro);
        Raza lab = new Raza();
        lab.setEspecie(perro);
        lab.setNombre("Labrador");
        lab = razas.save(lab);
        max = mascotas.save(mascota("Max", p, lab));
        luna = mascotas.save(mascota("Luna", p, lab));

        consulta = new Servicio();
        consulta.setNombre("Consulta general");
        consulta.setDescripcion("Revisión");
        consulta.setDuracionMinutos((short) 30);
        consulta.setPrecioReferencia(new BigDecimal("15000"));
        consulta = servicios.save(consulta);
    }

    @Test
    @DisplayName("Válido 1: agendar → confirmar → iniciar → registrar atención; queda en el historial y la bitácora")
    void cicloCompleto() {
        Cita cita = citas.agendar(form(max, LocalTime.of(9, 0)), recepcion.getId());
        citas.confirmar(cita.getId(), recepcion.getId());
        citas.iniciarAtencion(cita.getId(), sesionVet);

        AtencionForm a = new AtencionForm();
        a.setDiagnostico("Paciente sano");
        a.setPesoKg(new BigDecimal("30.10"));
        a.setTemperaturaC(new BigDecimal("38.5"));
        citas.registrarAtencion(cita.getId(), a, sesionVet);

        assertThat(cita.getEstado()).isEqualTo(EstadoCita.ATENDIDA);
        assertThat(atenciones.historialDeMascota(max.getId())).hasSize(1);
        assertThat(mascotas.findById(max.getId()).orElseThrow().getPesoKg()).isEqualByComparingTo("30.10");
        assertThat(historial.findByCitaIdOrderByFechaHoraAscIdAsc(cita.getId()))
                .extracting(HistorialEstadoCita::getEstadoNuevo)
                .containsExactly(EstadoCita.PROGRAMADA, EstadoCita.CONFIRMADA, EstadoCita.EN_ATENCION, EstadoCita.ATENDIDA);
    }

    @Test
    @DisplayName("Error 1 contra la base: dos citas del mismo veterinario que se traslapan")
    void choqueDeHorario() {
        citas.agendar(form(max, LocalTime.of(9, 0)), recepcion.getId());
        assertThatThrownBy(() -> citas.agendar(form(luna, LocalTime.of(9, 0)), recepcion.getId()))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El veterinario ya tiene una cita en ese horario.");
        // Una cita cancelada libera el horario (RN-03 solo cuenta citas activas)
        Cita primera = citas.agenda(LocalDate.of(2026, 11, 25), null, null, 0,
                new UsuarioAutenticado(recepcion, null)).getContent().get(0);
        citas.cancelar(primera.getId(), "El propietario no puede asistir", recepcion.getId());
        assertThat(citas.agendar(form(luna, LocalTime.of(9, 0)), recepcion.getId()).getEstado())
                .isEqualTo(EstadoCita.PROGRAMADA);
    }

    private CitaForm form(Mascota m, LocalTime hora) {
        CitaForm f = new CitaForm();
        f.setIdMascota(m.getId());
        f.setIdVeterinario(vet.getId());
        f.setIdServicio(consulta.getId());
        f.setFecha(LocalDate.of(2026, 11, 25));
        f.setHora(hora);
        f.setMotivo("Revisión general");
        return f;
    }

    private static Usuario usuario(String nombreUsuario, Rol rol) {
        Usuario u = new Usuario();
        u.setRol(rol);
        u.setNombreUsuario(nombreUsuario);
        u.setContrasenaHash("$2a$10$abcdefghijklmnopqrstuuJ0rN8v6l9yK5cFh4F1JcK8nQ0bE7sZ2");
        u.setNombre("Nombre");
        u.setApellidos("Apellido");
        u.setCorreo(nombreUsuario + "@huellitas.example");
        return u;
    }

    private static Mascota mascota(String nombre, Propietario p, Raza r) {
        Mascota m = new Mascota();
        m.setNombre(nombre);
        m.setPropietario(p);
        m.setRaza(r);
        m.setSexo("M");
        m.setPesoKg(new BigDecimal("30.00"));
        m.setColor("Dorado");
        return m;
    }
}
