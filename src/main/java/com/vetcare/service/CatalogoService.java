package com.vetcare.service;

import com.vetcare.entity.*;
import com.vetcare.repository.*;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Listas de apoyo para formularios y consultas de catálogo (RF-03, RF-06). */
@Service
@Transactional(readOnly = true)
public class CatalogoService {

    private final ServicioRepository servicios;
    private final VeterinarioRepository veterinarios;
    private final MascotaRepository mascotas;
    private final UsuarioRepository usuarios;
    private final PropietarioRepository propietarios;
    private final RazaRepository razas;
    private final AtencionRepository atenciones;

    public CatalogoService(ServicioRepository servicios, VeterinarioRepository veterinarios,
                           MascotaRepository mascotas, UsuarioRepository usuarios,
                           PropietarioRepository propietarios, RazaRepository razas,
                           AtencionRepository atenciones) {
        this.servicios = servicios;
        this.veterinarios = veterinarios;
        this.mascotas = mascotas;
        this.usuarios = usuarios;
        this.propietarios = propietarios;
        this.razas = razas;
        this.atenciones = atenciones;
    }

    public List<Servicio> todosLosServicios() {
        return servicios.findAllByOrderByActivoDescNombreAsc();
    }

    public List<Servicio> serviciosActivos() {
        return servicios.findByActivoTrueOrderByNombre();
    }

    public List<Veterinario> veterinariosActivos() {
        return veterinarios.findActivos();
    }

    public List<Veterinario> todosLosVeterinarios() {
        return veterinarios.findAll();
    }

    public List<Mascota> mascotasAgendables() {
        return mascotas.findActivasConPropietarioActivo();
    }

    public List<Usuario> usuarios() {
        return usuarios.findAllByOrderByActivoDescNombreAsc();
    }

    public List<Propietario> propietarios() {
        return propietarios.findAll(Sort.by("apellidos", "nombre"));
    }

    public List<Raza> razasActivas() {
        return razas.activas();
    }

    public List<Atencion> historialDeMascota(Integer idMascota) {
        return atenciones.historialDeMascota(idMascota);
    }
}
