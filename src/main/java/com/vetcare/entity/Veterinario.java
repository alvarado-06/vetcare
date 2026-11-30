package com.vetcare.entity;

import jakarta.persistence.*;

/** Perfil profesional asociado 1:1 a un usuario con rol Veterinario (RF-03). */
@Entity
@Table(name = "veterinario")
public class Veterinario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_veterinario")
    private Integer id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false, unique = true)
    private Usuario usuario;

    @Column(name = "codigo_colegiado", nullable = false, length = 15, unique = true)
    private String codigoColegiado;

    @Column(nullable = false, length = 60)
    private String especialidad;

    public Integer getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getCodigoColegiado() { return codigoColegiado; }
    public void setCodigoColegiado(String codigoColegiado) { this.codigoColegiado = codigoColegiado; }
    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getNombreCompleto() {
        return usuario.getNombreCompleto();
    }

    public boolean isActivo() {
        return usuario.isActivo();
    }
}
