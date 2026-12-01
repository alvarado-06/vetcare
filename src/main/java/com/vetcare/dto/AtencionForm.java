package com.vetcare.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Datos de la atención veterinaria (RF-15, RN-08, RN-13). */
public class AtencionForm {

    @NotBlank(message = "El diagnóstico es obligatorio.")
    @Size(max = 500, message = "El diagnóstico admite como máximo 500 caracteres.")
    private String diagnostico;

    @Size(max = 500, message = "El tratamiento admite como máximo 500 caracteres.")
    private String tratamiento;

    @NotNull(message = "Indique el peso.")
    @DecimalMin(value = "0.01", message = "El peso debe ser mayor que 0 kg.")
    @DecimalMax(value = "150", message = "El peso no puede ser mayor que 150 kg.")
    private BigDecimal pesoKg;

    @NotNull(message = "Indique la temperatura.")
    @DecimalMin(value = "30", message = "La temperatura debe estar entre 30 y 45 °C.")
    @DecimalMax(value = "45", message = "La temperatura debe estar entre 30 y 45 °C.")
    private BigDecimal temperaturaC;

    @Size(max = 500, message = "Las observaciones admiten como máximo 500 caracteres.")
    private String observaciones;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaProximoControl;

    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = limpiar(diagnostico); }
    public String getTratamiento() { return tratamiento; }
    public void setTratamiento(String tratamiento) { this.tratamiento = limpiar(tratamiento); }
    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public BigDecimal getTemperaturaC() { return temperaturaC; }
    public void setTemperaturaC(BigDecimal temperaturaC) { this.temperaturaC = temperaturaC; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = limpiar(observaciones); }
    public LocalDate getFechaProximoControl() { return fechaProximoControl; }
    public void setFechaProximoControl(LocalDate fechaProximoControl) { this.fechaProximoControl = fechaProximoControl; }

    /** Texto recortado; una cadena vacía se guarda como nulo. */
    static String limpiar(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
