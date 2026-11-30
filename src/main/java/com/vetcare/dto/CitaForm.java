package com.vetcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Datos del formulario para agendar una cita (RF-08). */
public class CitaForm {

    @NotNull(message = "Seleccione la mascota.")
    private Integer idMascota;

    @NotNull(message = "Seleccione el veterinario.")
    private Integer idVeterinario;

    @NotNull(message = "Seleccione el servicio.")
    private Short idServicio;

    @NotNull(message = "Indique la fecha.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Seleccione la hora.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime hora;

    @NotBlank(message = "Describa el motivo de la cita.")
    @Size(min = 5, max = 200, message = "El motivo debe tener entre 5 y 200 caracteres.")
    private String motivo;

    public Integer getIdMascota() { return idMascota; }
    public void setIdMascota(Integer idMascota) { this.idMascota = idMascota; }
    public Integer getIdVeterinario() { return idVeterinario; }
    public void setIdVeterinario(Integer idVeterinario) { this.idVeterinario = idVeterinario; }
    public Short getIdServicio() { return idServicio; }
    public void setIdServicio(Short idServicio) { this.idServicio = idServicio; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo == null ? null : motivo.trim(); }
}
