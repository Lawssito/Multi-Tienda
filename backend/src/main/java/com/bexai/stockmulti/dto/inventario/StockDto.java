package com.bexai.stockmulti.dto.inventario;

/** Stock de un producto en una sucursal. */
public record StockDto(Long productoId, String nombre, String codigoBarras, String categoria,
                       int stockMinimo, Long sucursalId, String sucursalNombre, int cantidad,
                       boolean bajoMinimo) {}
