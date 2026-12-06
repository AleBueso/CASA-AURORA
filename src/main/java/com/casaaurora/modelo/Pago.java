package com.casaaurora.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Pago o anticipo que un cliente hace por un pedido.
 * Un pedido puede tener varios pagos; el saldo es el total del pedido menos la suma de sus pagos.
 */
@Entity
@Table(name = "pago", indexes = @Index(name = "idx_pago_pedido", columnList = "pedido_id"))
@PoliticaAcceso({"pago_lectura_solo_admin", "pago_escritura_solo_admin"})
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(nullable = false)
    private LocalDate fecha;

    /** Efectivo, Transferencia o Depósito. */
    @Column(nullable = false, length = 20)
    private String forma;

    protected Pago() {
    }

    public Pago(Pedido pedido, BigDecimal monto, LocalDate fecha, String forma) {
        this.pedido = pedido;
        this.monto = monto;
        this.fecha = fecha;
        this.forma = forma;
    }

    public Long getId() { return id; }
    public Pedido getPedido() { return pedido; }
    public BigDecimal getMonto() { return monto; }
    public LocalDate getFecha() { return fecha; }
    public String getForma() { return forma; }
}