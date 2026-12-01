package com.vetcare.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Nueva fecha y hora de una cita (RF-11, RN-07). */
public class ReprogramarForm {

    @NotNull(message = "Indique la nueva fecha.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Seleccione la nueva hora.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime hora;

    @Size(max = 150, message = "El comentario admite como máximo 150 caracteres.")
    private String comentario;

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario == null ? null : comentario.trim(); }
}
