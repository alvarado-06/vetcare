package com.vetcare.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

@Entity
@Table(name = "mascota")
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mascota")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_propietario", nullable = false)
    private Propietario propietario;

    /** La especie se obtiene a través de la raza (3FN). */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_raza", nullable = false)
    private Raza raza;

    @Column(nullable = false, length = 40)
    private String nombre;

    /** M = macho, H = hembra. */
    @Column(nullable = false, columnDefinition = "char(1)")
    private String sexo;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "peso_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal pesoKg;

    @Column(nullable = false, length = 40)
    private String color;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "fecha_registro", nullable = false, insertable = false, updatable = false,
            columnDefinition = "datetime default current_timestamp")
    private LocalDateTime fechaRegistro;

    public Integer getId() { return id; }
    public Propietario getPropietario() { return propietario; }
    public void setPropietario(Propietario propietario) { this.propietario = propietario; }
    public Raza getRaza() { return raza; }
    public void setRaza(Raza raza) { this.raza = raza; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getSexo() { return sexo; }
    public void setSexo(String sexo) { this.sexo = sexo; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }

    public Especie getEspecie() {
        return raza.getEspecie();
    }

    public String getSexoTexto() {
        return "H".equals(sexo) ? "Hembra" : "Macho";
    }

    /** Edad legible, por ejemplo «3 años» o «7 meses». */
    public String getEdadTexto() {
        if (fechaNacimiento == null) {
            return "Desconocida";
        }
        Period p = Period.between(fechaNacimiento, LocalDate.now());
        if (p.getYears() > 0) {
            return p.getYears() + (p.getYears() == 1 ? " año" : " años");
        }
        return p.getMonths() + (p.getMonths() == 1 ? " mes" : " meses");
    }
}
