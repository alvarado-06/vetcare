package com.vetcare.service;

import com.vetcare.dto.ServicioForm;
import com.vetcare.entity.Servicio;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogo de servicios de la clínica (RF-06, RN-11). */
@Service
public class ServicioService {

    private final ServicioRepository servicios;

    public ServicioService(ServicioRepository servicios) {
        this.servicios = servicios;
    }

    @Transactional(readOnly = true)
    public Servicio obtener(Short id) {
        return servicios.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El servicio " + id + " no existe."));
    }

    @Transactional
    public Servicio guardar(ServicioForm form) {
        short idActual = form.getId() == null ? 0 : form.getId();
        if (servicios.existsByNombreIgnoreCaseAndIdNot(form.getNombre(), idActual)) {
            throw new ReglaNegocioException("nombre", "Ya existe un servicio con ese nombre.");
        }
        Servicio s = form.getId() == null ? new Servicio() : obtener(form.getId());
        s.setNombre(form.getNombre());
        s.setDescripcion(form.getDescripcion());
        s.setDuracionMinutos(form.getDuracionMinutos());
        s.setPrecioReferencia(form.getPrecioReferencia());
        return servicios.save(s);
    }

    /** Un servicio desactivado deja de aparecer al agendar, pero las citas anteriores lo conservan. */
    @Transactional
    public Servicio cambiarEstado(Short id, boolean activo) {
        Servicio s = obtener(id);
        s.setActivo(activo);
        return s;
    }
}
