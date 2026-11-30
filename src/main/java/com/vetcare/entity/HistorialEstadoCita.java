package com.vetcare.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Registro de la bitácora de cambios de estado de una cita (RF-17). */
@Entity
@Table(name = "historial_estado_cita")
public class HistorialEstadoCita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historial")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cita", nullable = false)
    private Cita cita;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", length = 12)
    private EstadoCita estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, length = 12)
    private EstadoCita estadoNuevo;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(nullable = false, length = 200)
    private String comentario;

    protected HistorialEstadoCita() {
    }

    public HistorialEstadoCita(Cita cita, Usuario usuario, EstadoCita anterior, EstadoCita nuevo,
                               LocalDateTime fechaHora, String comentario) {
        this.cita = cita;
        this.usuario = usuario;
        this.estadoAnterior = anterior;
        this.estadoNuevo = nuevo;
        this.fechaHora = fechaHora;
        this.comentario = comentario;
    }

    public Integer getId() { return id; }
    public Cita getCita() { return cita; }
    public Usuario getUsuario() { return usuario; }
    public EstadoCita getEstadoAnterior() { return estadoAnterior; }
    public EstadoCita getEstadoNuevo() { return estadoNuevo; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getComentario() { return comentario; }
}
