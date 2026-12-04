package com.bexai.stockmulti.model.recepcion;

import com.bexai.stockmulti.model.inventario.Producto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MODEL: tabla "recepcion_detalles". [esperado] se copia del despacho al iniciar
 * (0 si el producto no venía en la caja).
 */
@Entity
@Table(name = "recepcion_detalles",
        uniqueConstraints = @UniqueConstraint(columnNames = {"recepcion_id", "producto_id"}))
@Data
@NoArgsConstructor
public class RecepcionDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recepcion_id")
    private Recepcion recepcion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false)
    private int esperado;

    @Column(nullable = false)
    private int recibido;

    @Column(nullable = false)
    private int danado;

    @Column(name = "motivo_danado", length = 30)
    private String motivoDanado;

    @Column(length = 150)
    private String nota;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private DecisionRecepcion decision;

    public int faltan() { return Math.max(esperado - recibido, 0); }
    public int sobran() { return Math.max(recibido - esperado, 0); }
    public int buenas() { return Math.max(recibido - danado, 0); }
    public boolean conProblema() { return faltan() > 0 || sobran() > 0 || danado > 0; }
}
