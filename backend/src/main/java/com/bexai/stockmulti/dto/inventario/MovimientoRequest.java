package com.bexai.stockmulti.dto.inventario;

import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Registrar un movimiento. ENTRADA/SALIDA: cantidad = unidades (mínimo 1).
 * AJUSTE: cantidad = nuevo total y el motivo es obligatorio.
 */
public record MovimientoRequest(
        @NotNull(message = "El producto es obligatorio") Long productoId,
        @NotNull(message = "La sucursal es obligatoria") Long sucursalId,
        @NotNull(message = "El tipo es obligatorio") TipoMovimiento tipo,
        @NotNull(message = "La cantidad es obligatoria")
        @Min(value = 0, message = "La cantidad no puede ser negativa") Integer cantidad,
        @Size(max = 120, message = "El motivo no puede superar 120 caracteres") String motivo
) {}
