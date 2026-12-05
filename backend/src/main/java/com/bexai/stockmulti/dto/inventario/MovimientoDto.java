package com.bexai.stockmulti.dto.inventario;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.model.inventario.Movimiento;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;

public record MovimientoDto(Long id, Long productoId, String productoNombre, String codigoBarras,
                            Long sucursalId, String sucursalNombre, TipoMovimiento tipo, int cantidad,
                            String motivo, int stockAnterior, int stockPosterior, Long fechaHora,
                            String usuarioNombre) {
    public static MovimientoDto from(Movimiento m) {
        return new MovimientoDto(m.getId(), m.getProducto().getId(), m.getProducto().getNombre(),
                m.getProducto().getCodigoBarras(), m.getSucursal().getId(), m.getSucursal().getNombre(),
                m.getTipo(), m.getCantidad(), m.getMotivo(), m.getStockAnterior(), m.getStockPosterior(),
                Fechas.ms(m.getFechaHora()), m.getUsuario() != null ? m.getUsuario().getNombre() : null);
    }
}
