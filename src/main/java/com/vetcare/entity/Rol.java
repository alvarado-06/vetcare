package com.vetcare.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "rol")
public class Rol {

    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String RECEPCIONISTA = "RECEPCIONISTA";
    public static final String VETERINARIO = "VETERINARIO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol", columnDefinition = "tinyint")
    private Integer id;

    @Column(nullable = false, length = 20, unique = true)
    private String nombre;

    @Column(nullable = false, length = 150)
    private String descripcion;

    protected Rol() {
    }

    public Rol(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }

    /** Nombre legible para la interfaz. */
    public String getEtiqueta() {
        return switch (nombre) {
            case ADMINISTRADOR -> "Administrador";
            case RECEPCIONISTA -> "Recepcionista";
            case VETERINARIO -> "Veterinario";
            default -> nombre;
        };
    }
}
