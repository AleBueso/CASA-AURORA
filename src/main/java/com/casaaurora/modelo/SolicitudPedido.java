package com.casaaurora.modelo;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Pedido que un cliente envía desde la página pública.
 * No entra a la fila de pedidos hasta que Ruth lo acepta; si lo acepta, queda ligado al Pedido creado.
 */
@Entity
@Table(name = "solicitud_pedido", indexes = @Index(name = "idx_solicitud_estado", columnList = "estado"))
@PoliticaAcceso({"solicitud_insercion_publica", "solicitud_lectura_y_decision_solo_admin"})
public class SolicitudPedido {

    public enum Estado { POR_CONFIRMAR, ACEPTADA, RECHAZADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 20)
    private String telefono;

    @Column(nullable = false)
    private int cantidad;

    @Column(name = "fecha_entrega", nullable = false)
    private LocalDate fechaEntrega;

    @Column(length = 300)
    private String comentario;

    @Column(name = "recibida_en", nullable = false)
    private LocalDateTime recibidaEn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Estado estado;

    /** Pedido creado cuando Ruth acepta la solicitud. */
    @OneToOne
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    protected SolicitudPedido() {
    }

    public SolicitudPedido(String nombre, String telefono, int cantidad, LocalDate fechaEntrega,
                           String comentario, LocalDateTime recibidaEn) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.cantidad = cantidad;
        this.fechaEntrega = fechaEntrega;
        this.comentario = comentario;
        this.recibidaEn = recibidaEn;
        this.estado = Estado.POR_CONFIRMAR;
    }

    public void aceptar(Pedido pedidoCreado) {
        this.estado = Estado.ACEPTADA;
        this.pedido = pedidoCreado;
    }

    public void rechazar() {
        this.estado = Estado.RECHAZADA;
    }
    
    /** El pedido que se creó con esta solicitud fue cancelado: se desvincula y la solicitud queda rechazada. */
    public void pedidoCancelado() {
        this.pedido = null;
        this.estado = Estado.RECHAZADA;
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getTelefono() { return telefono; }
    public int getCantidad() { return cantidad; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public String getComentario() { return comentario; }
    public LocalDateTime getRecibidaEn() { return recibidaEn; }
    public Estado getEstado() { return estado; }
    public Pedido getPedido() { return pedido; }
}