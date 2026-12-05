package com.bexai.stockmulti.dto.inventario;

import com.bexai.stockmulti.model.inventario.Producto;

/** Producto con su stock total (suma de todas las sucursales). */
public record ProductoDto(Long id, String nombre, String codigoBarras, String categoria,
                          int stockMinimo, int stockTotal) {
    public static ProductoDto from(Producto p, int stockTotal) {
        return new ProductoDto(p.getId(), p.getNombre(), p.getCodigoBarras(), p.getCategoria(),
                p.getStockMinimo(), stockTotal);
    }
}
