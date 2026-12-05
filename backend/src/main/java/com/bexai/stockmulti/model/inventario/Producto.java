package com.bexai.stockmulti.model.inventario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MODEL: tabla "productos", el catálogo común a todas las sucursales.
 * El stock NO se guarda aquí: está por sucursal en StockSucursal (el total se calcula sumando).
 */
@Entity
@Table(name = "productos")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    // Código que lee el escáner (EAN-13). Único: no puede haber dos productos con el mismo.
    @Column(name = "codigo_barras", nullable = false, unique = true, length = 30)
    private String codigoBarras;

    @Column(length = 50)
    private String categoria;

    // Bajo este stock (en una sucursal) el producto está "bajo mínimo"
    @Column(name = "stock_minimo", nullable = false)
    private int stockMinimo = 10;
}
