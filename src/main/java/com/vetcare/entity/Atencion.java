package com.vetcare.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Atención veterinaria registrada al finalizar una cita; forma parte del historial clínico (RN-14). */
@Entity
@Table(name = "atencion")
public class Atencion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_atencion")
    private Integer id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cita", nullable = false, unique = true)
    private Cita cita;

    @Column(nullable = false, length = 500)
    private String diagnostico;

    @Column(length = 500)
    private String tratamiento;

    @Column(name = "peso_kg", nullable = false, precision = 5, scale = 2)
    private BigDecimal pesoKg;

    @Column(name = "temperatura_c", nullable = false, precision = 4, scale = 1)
    private BigDecimal temperaturaC;

    @Column(length = 500)
    private String observaciones;

    @Column(name = "fecha_proximo_control")
    private LocalDate fechaProximoControl;

    @Column(name = "fecha_registro", nullable = false, insertable = false, updatable = false,
            columnDefinition = "datetime default current_timestamp")
    private LocalDateTime fechaRegistro;

    public Integer getId() { return id; }
    public Cita getCita() { return cita; }
    public void setCita(Cita cita) { this.cita = cita; }
    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
    public String getTratamiento() { return tratamiento; }
    public void setTratamiento(String tratamiento) { this.tratamiento = tratamiento; }
    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public BigDecimal getTemperaturaC() { return temperaturaC; }
    public void setTemperaturaC(BigDecimal temperaturaC) { this.temperaturaC = temperaturaC; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDate getFechaProximoControl() { return fechaProximoControl; }
    public void setFechaProximoControl(LocalDate fechaProximoControl) { this.fechaProximoControl = fechaProximoControl; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
}
