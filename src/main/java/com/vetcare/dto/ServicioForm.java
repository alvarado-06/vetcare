package com.vetcare.dto;

import com.vetcare.entity.Servicio;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Datos del formulario de servicio (RF-06). */
public class ServicioForm {

    private Short id;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 60, message = "El nombre admite como máximo 60 caracteres.")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 200, message = "La descripción admite como máximo 200 caracteres.")
    private String descripcion;

    @NotNull(message = "Indique la duración.")
    @Min(value = 15, message = "La duración mínima es de 15 minutos.")
    @Max(value = 540, message = "La duración máxima es de 540 minutos.")
    private Short duracionMinutos;

    @NotNull(message = "Indique el precio de referencia.")
    @DecimalMin(value = "0", message = "El precio no puede ser negativo.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo dos decimales.")
    private BigDecimal precioReferencia;

    public static ServicioForm desde(Servicio s) {
        ServicioForm f = new ServicioForm();
        f.id = s.getId();
        f.nombre = s.getNombre();
        f.descripcion = s.getDescripcion();
        f.duracionMinutos = s.getDuracionMinutos();
        f.precioReferencia = s.getPrecioReferencia();
        return f;
    }

    public Short getId() { return id; }
    public void setId(Short id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion == null ? null : descripcion.trim(); }
    public Short getDuracionMinutos() { return duracionMinutos; }
    public void setDuracionMinutos(Short duracionMinutos) { this.duracionMinutos = duracionMinutos; }
    public BigDecimal getPrecioReferencia() { return precioReferencia; }
    public void setPrecioReferencia(BigDecimal precioReferencia) { this.precioReferencia = precioReferencia; }
}
