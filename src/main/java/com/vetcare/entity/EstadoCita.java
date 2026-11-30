package com.vetcare.entity;

import java.util.Set;

/** Estados de una cita (Tabla 8, RN-10). */
public enum EstadoCita {
    PROGRAMADA("Programada"),
    CONFIRMADA("Confirmada"),
    EN_ATENCION("En atención"),
    ATENDIDA("Atendida"),
    CANCELADA("Cancelada"),
    NO_ASISTIO("No asistió");

    /** Estados que ocupan la agenda del veterinario (RN-03 y RN-04). */
    public static final Set<EstadoCita> ACTIVOS = Set.of(PROGRAMADA, CONFIRMADA, EN_ATENCION);

    private final String etiqueta;

    EstadoCita(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esFinal() {
        return this == ATENDIDA || this == CANCELADA || this == NO_ASISTIO;
    }
}
