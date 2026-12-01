package com.vetcare.dto;

import com.vetcare.entity.Mascota;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Datos del formulario de mascota (RF-05, RN-13). */
public class MascotaForm {

    private Integer id;

    @NotNull(message = "Seleccione el propietario.")
    private Integer idPropietario;

    @NotNull(message = "Seleccione la especie y la raza.")
    private Short idRaza;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 40, message = "El nombre admite como máximo 40 caracteres.")
    private String nombre;

    @NotBlank(message = "Seleccione el sexo.")
    @Pattern(regexp = "^$|^[MH]$", message = "Seleccione macho o hembra.")
    private String sexo;

    @PastOrPresent(message = "La fecha de nacimiento no puede ser futura.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;

    @NotNull(message = "Indique el peso.")
    @DecimalMin(value = "0.01", message = "El peso debe ser mayor que 0 kg.")
    @DecimalMax(value = "150", message = "El peso no puede ser mayor que 150 kg.")
    @Digits(integer = 3, fraction = 2, message = "Use como máximo dos decimales.")
    private BigDecimal pesoKg;

    @NotBlank(message = "El color es obligatorio.")
    @Size(max = 40, message = "El color admite como máximo 40 caracteres.")
    private String color;

    public static MascotaForm desde(Mascota m) {
        MascotaForm f = new MascotaForm();
        f.id = m.getId();
        f.idPropietario = m.getPropietario().getId();
        f.idRaza = m.getRaza().getId();
        f.nombre = m.getNombre();
        f.sexo = m.getSexo();
        f.fechaNacimiento = m.getFechaNacimiento();
        f.pesoKg = m.getPesoKg();
        f.color = m.getColor();
        return f;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getIdPropietario() { return idPropietario; }
    public void setIdPropietario(Integer idPropietario) { this.idPropietario = idPropietario; }
    public Short getIdRaza() { return idRaza; }
    public void setIdRaza(Short idRaza) { this.idRaza = idRaza; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }
    public String getSexo() { return sexo; }
    public void setSexo(String sexo) { this.sexo = sexo; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public BigDecimal getPesoKg() { return pesoKg; }
    public void setPesoKg(BigDecimal pesoKg) { this.pesoKg = pesoKg; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color == null ? null : color.trim(); }
}
