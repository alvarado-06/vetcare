package com.vetcare.service;

import com.vetcare.entity.Mascota;
import com.vetcare.entity.Servicio;
import com.vetcare.entity.Usuario;
import com.vetcare.entity.Veterinario;
import com.vetcare.repository.MascotaRepository;
import com.vetcare.repository.ServicioRepository;
import com.vetcare.repository.UsuarioRepository;
import com.vetcare.repository.VeterinarioRepository;
import java.util.List;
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

    public CatalogoService(ServicioRepository servicios, VeterinarioRepository veterinarios,
                           MascotaRepository mascotas, UsuarioRepository usuarios) {
        this.servicios = servicios;
        this.veterinarios = veterinarios;
        this.mascotas = mascotas;
        this.usuarios = usuarios;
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
}
