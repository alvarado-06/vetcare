package com.vetcare.entity;

import jakarta.persistence.*;

/** Raza de una especie. Separarla evita la dependencia transitiva mascota → raza → especie (3FN). */
@Entity
@Table(name = "raza", uniqueConstraints = @UniqueConstraint(columnNames = {"id_especie", "nombre"}))
public class Raza {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_raza")
    private Short id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_especie", nullable = false)
    private Especie especie;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false)
    private boolean activo = true;

    public Short getId() { return id; }
    public Especie getEspecie() { return especie; }
    public void setEspecie(Especie especie) { this.especie = especie; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
