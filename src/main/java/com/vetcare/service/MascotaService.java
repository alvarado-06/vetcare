package com.vetcare.service;

import com.vetcare.dto.MascotaForm;
import com.vetcare.entity.*;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro, consulta, edición y desactivación de mascotas e historial clínico (RF-05, RF-07, RF-16). */
@Service
public class MascotaService {

    private final MascotaRepository mascotas;
    private final EspecieRepository especies;
    private final RazaRepository razas;
    private final PropietarioRepository propietarios;
    private final AtencionRepository atenciones;
    private final CitaRepository citas;
    private final Clock reloj;

    public MascotaService(MascotaRepository mascotas, EspecieRepository especies, RazaRepository razas,
                          PropietarioRepository propietarios, AtencionRepository atenciones,
                          CitaRepository citas, Clock reloj) {
        this.mascotas = mascotas;
        this.especies = especies;
        this.razas = razas;
        this.propietarios = propietarios;
        this.atenciones = atenciones;
        this.citas = citas;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public Page<Mascota> buscar(String texto, Short idEspecie, int pagina) {
        String filtro = texto == null ? "" : texto.trim();
        return mascotas.buscar(filtro, idEspecie,
                PageRequest.of(Math.max(pagina, 0), PropietarioService.TAMANO_PAGINA, Sort.by("nombre")));
    }

    @Transactional(readOnly = true)
    public Mascota obtener(Integer id) {
        return mascotas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La mascota " + id + " no existe."));
    }

    @Transactional(readOnly = true)
    public List<Mascota> dePropietario(Integer idPropietario) {
        return mascotas.findByPropietarioIdOrderByNombre(idPropietario);
    }

    @Transactional(readOnly = true)
    public List<Atencion> historialClinico(Integer idMascota) {
        return atenciones.historialDeMascota(idMascota);
    }

    @Transactional(readOnly = true)
    public List<Cita> citas(Integer idMascota) {
        return citas.findByMascotaIdOrderByFechaHoraInicioDesc(idMascota);
    }

    @Transactional(readOnly = true)
    public List<Especie> especies() {
        return especies.findAllByOrderByNombre();
    }

    /** RF-05 y RN-13: la mascota pertenece a un propietario activo; fecha no futura y peso entre 0 y 150 kg. */
    @Transactional
    public Mascota guardar(MascotaForm form) {
        Propietario dueno = propietarios.findById(form.getIdPropietario())
                .orElseThrow(() -> new ReglaNegocioException("idPropietario", "El propietario seleccionado no existe."));
        Raza raza = razas.findById(form.getIdRaza())
                .orElseThrow(() -> new ReglaNegocioException("idRaza", "La raza seleccionada no existe."));
        Mascota m = form.getId() == null ? new Mascota() : obtener(form.getId());
        boolean cambiaDueno = m.getPropietario() == null || !m.getPropietario().getId().equals(dueno.getId());
        if (cambiaDueno && !dueno.isActivo()) {
            throw new ReglaNegocioException("idPropietario", "El propietario está desactivado.");
        }
        if (form.getFechaNacimiento() != null && form.getFechaNacimiento().isAfter(LocalDate.now(reloj))) {
            throw new ReglaNegocioException("fechaNacimiento", "La fecha de nacimiento no puede ser futura.");
        }
        m.setPropietario(dueno);
        m.setRaza(raza);
        m.setNombre(form.getNombre());
        m.setSexo(form.getSexo());
        m.setFechaNacimiento(form.getFechaNacimiento());
        m.setPesoKg(form.getPesoKg());
        m.setColor(form.getColor());
        return mascotas.save(m);
    }

    /**
     * RN-11: las mascotas no se borran, se desactivan. No se desactiva una mascota con citas
     * pendientes, ni se activa la de un propietario desactivado.
     */
    @Transactional
    public Mascota cambiarEstado(Integer id, boolean activo) {
        Mascota m = obtener(id);
        if (!activo && citas.countByMascotaIdAndEstadoIn(id, EstadoCita.ACTIVOS) > 0) {
            throw new ReglaNegocioException(m.getNombre() + " tiene citas pendientes. Cancélelas antes de desactivarla.");
        }
        if (activo && !m.getPropietario().isActivo()) {
            throw new ReglaNegocioException("Active primero al propietario " + m.getPropietario().getNombreCompleto() + ".");
        }
        m.setActivo(activo);
        return m;
    }
}
