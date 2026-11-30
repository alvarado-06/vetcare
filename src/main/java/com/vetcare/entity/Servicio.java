package com.vetcare.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "servicio")
public class Servicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_servicio")
    private Short id;

    @Column(nullable = false, length = 60, unique = true)
    private String nombre;

    @Column(nullable = false, length = 200)
    private String descripcion;

    @Column(name = "duracion_minutos", nullable = false)
    private Short duracionMinutos;

    @Column(name = "precio_referencia", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioReferencia;

    @Column(nullable = false)
    private boolean activo = true;

    public Short getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Short getDuracionMinutos() { return duracionMinutos; }
    public void setDuracionMinutos(Short duracionMinutos) { this.duracionMinutos = duracionMinutos; }
    public BigDecimal getPrecioReferencia() { return precioReferencia; }
    public void setPrecioReferencia(BigDecimal precioReferencia) { this.precioReferencia = precioReferencia; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
