package com.vetcare.service;

import com.vetcare.entity.Especie;
import com.vetcare.entity.Raza;
import com.vetcare.exception.RecursoNoEncontradoException;
import com.vetcare.exception.ReglaNegocioException;
import com.vetcare.repository.EspecieRepository;
import com.vetcare.repository.RazaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogo de especies y razas (RF-06). */
@Service
public class EspecieService {

    private final EspecieRepository especies;
    private final RazaRepository razas;

    public EspecieService(EspecieRepository especies, RazaRepository razas) {
        this.especies = especies;
        this.razas = razas;
    }

    @Transactional(readOnly = true)
    public List<Especie> especies() {
        return especies.findAllByOrderByNombre();
    }

    @Transactional(readOnly = true)
    public List<Raza> razas() {
        return razas.todasOrdenadas();
    }

    @Transactional
    public Especie agregarEspecie(String nombre) {
        String n = limpiar(nombre, 40, "El nombre de la especie");
        if (especies.existsByNombreIgnoreCase(n)) {
            throw new ReglaNegocioException("Ya existe la especie «" + n + "».");
        }
        Especie e = new Especie();
        e.setNombre(n);
        e = especies.save(e);
        // Toda especie nueva recibe una raza «Mestizo» para registrar animales sin raza definida
        Raza mestizo = new Raza();
        mestizo.setEspecie(e);
        mestizo.setNombre("Mestizo");
        razas.save(mestizo);
        return e;
    }

    @Transactional
    public Raza agregarRaza(Short idEspecie, String nombre) {
        Especie e = especies.findById(idEspecie)
                .orElseThrow(() -> new RecursoNoEncontradoException("La especie " + idEspecie + " no existe."));
        String n = limpiar(nombre, 60, "El nombre de la raza");
        if (razas.existsByEspecieIdAndNombreIgnoreCase(idEspecie, n)) {
            throw new ReglaNegocioException("La especie " + e.getNombre() + " ya tiene la raza «" + n + "».");
        }
        Raza r = new Raza();
        r.setEspecie(e);
        r.setNombre(n);
        return razas.save(r);
    }

    @Transactional
    public Especie cambiarEstadoEspecie(Short id, boolean activo) {
        Especie e = especies.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La especie " + id + " no existe."));
        e.setActivo(activo);
        return e;
    }

    @Transactional
    public Raza cambiarEstadoRaza(Short id, boolean activo) {
        Raza r = razas.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La raza " + id + " no existe."));
        r.setActivo(activo);
        return r;
    }

    private static String limpiar(String valor, int max, String campo) {
        String v = valor == null ? "" : valor.trim();
        if (v.isEmpty()) {
            throw new ReglaNegocioException(campo + " es obligatorio.");
        }
        if (v.length() > max) {
            throw new ReglaNegocioException(campo + " admite como máximo " + max + " caracteres.");
        }
        return v;
    }
}
