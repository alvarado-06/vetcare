package com.vetcare.service;

import com.vetcare.dto.PropietarioForm;
import com.vetcare.entity.Propietario;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.MascotaRepository;
import com.vetcare.repository.PropietarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro, consulta, edición y desactivación de propietarios (RF-04, RF-07, RN-11, RN-12). */
@Service
public class PropietarioService {

    public static final int TAMANO_PAGINA = 10; // RNF-03

    private final PropietarioRepository propietarios;
    private final MascotaRepository mascotas;

    public PropietarioService(PropietarioRepository propietarios, MascotaRepository mascotas) {
        this.propietarios = propietarios;
        this.mascotas = mascotas;
    }

    @Transactional(readOnly = true)
    public Page<Propietario> buscar(String texto, boolean soloActivos, int pagina) {
        String filtro = texto == null ? "" : texto.trim();
        return propietarios.buscar(filtro, soloActivos,
                PageRequest.of(Math.max(pagina, 0), TAMANO_PAGINA, Sort.by("apellidos", "nombre")));
    }

    @Transactional(readOnly = true)
    public Propietario obtener(Integer id) {
        return propietarios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El propietario " + id + " no existe."));
    }

    @Transactional
    public Propietario guardar(PropietarioForm form) {
        int idActual = form.getId() == null ? 0 : form.getId();
        // RN-12: identificación y correo únicos
        if (propietarios.existsByIdentificacionAndIdNot(form.getIdentificacion(), idActual)) {
            throw new ReglaNegocioException("identificacion", "Ya existe un propietario con esa identificación.");
        }
        if (propietarios.existsByCorreoIgnoreCaseAndIdNot(form.getCorreo(), idActual)) {
            throw new ReglaNegocioException("correo", "Ya existe un propietario con ese correo.");
        }
        Propietario p = form.getId() == null ? new Propietario() : obtener(form.getId());
        p.setIdentificacion(form.getIdentificacion());
        p.setNombre(form.getNombre());
        p.setApellidos(form.getApellidos());
        p.setTelefono(form.getTelefono());
        p.setCorreo(form.getCorreo().toLowerCase());
        p.setDireccion(form.getDireccion());
        return propietarios.save(p);
    }

    /** RN-11: no se elimina físicamente; un propietario con mascotas activas no puede desactivarse. */
    @Transactional
    public Propietario cambiarEstado(Integer id, boolean activo) {
        Propietario p = obtener(id);
        if (!activo && mascotas.countByPropietarioIdAndActivoTrue(id) > 0) {
            throw new ReglaNegocioException("No se puede desactivar a " + p.getNombreCompleto()
                    + " porque tiene mascotas activas. Desactive primero sus mascotas.");
        }
        p.setActivo(activo);
        return p;
    }
}
