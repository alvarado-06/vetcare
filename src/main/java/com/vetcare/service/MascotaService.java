package com.vetcare.service;

import com.vetcare.entity.Atencion;
import com.vetcare.entity.Cita;
import com.vetcare.entity.Especie;
import com.vetcare.entity.Mascota;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.repository.AtencionRepository;
import com.vetcare.repository.CitaRepository;
import com.vetcare.repository.EspecieRepository;
import com.vetcare.repository.MascotaRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta de mascotas e historial clínico (RF-05, RF-07, RF-16). */
@Service
public class MascotaService {

    private final MascotaRepository mascotas;
    private final EspecieRepository especies;
    private final AtencionRepository atenciones;
    private final CitaRepository citas;

    public MascotaService(MascotaRepository mascotas, EspecieRepository especies,
                          AtencionRepository atenciones, CitaRepository citas) {
        this.mascotas = mascotas;
        this.especies = especies;
        this.atenciones = atenciones;
        this.citas = citas;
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
}
