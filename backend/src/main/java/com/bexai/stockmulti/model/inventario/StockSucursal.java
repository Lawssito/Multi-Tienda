package com.bexai.stockmulti.model.inventario;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * MODEL: tabla "stock_sucursal". Cuántas unidades hay de un producto en una sucursal.
 * Es la fuente de verdad del stock. Una fila por par (producto, sucursal).
 */
@Entity
@Table(name = "stock_sucursal",
        uniqueConstraints = @UniqueConstraint(columnNames = {"producto_id", "sucursal_id"}))
@Data
@NoArgsConstructor
public class StockSucursal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    @Column(nullable = false)
    private int cantidad;

    public StockSucursal(Producto producto, Sucursal sucursal, int cantidad) {
        this.producto = producto;
        this.sucursal = sucursal;
        this.cantidad = cantidad;
    }
}
