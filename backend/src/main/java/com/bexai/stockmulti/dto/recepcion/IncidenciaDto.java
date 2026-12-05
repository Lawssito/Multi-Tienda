package com.bexai.stockmulti.dto.recepcion;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.model.recepcion.DecisionRecepcion;
import com.bexai.stockmulti.model.recepcion.RecepcionDetalle;

/** Línea con problema de una caja ya revisada, con lo que decidió el encargado (la ve gerencia). */
public record IncidenciaDto(Long detalleId, Long recepcionId, String codigo, String proveedor,
                            Long sucursalId, String sucursalNombre, Long productoId, String nombre,
                            int esperado, int recibido, int danado, String motivoDanado,
                            DecisionRecepcion decision, Long fecha) {
    public static IncidenciaDto from(RecepcionDetalle d) {
        var r = d.getRecepcion();
        return new IncidenciaDto(d.getId(), r.getId(), r.getDespacho().getCodigo(), r.getDespacho().getProveedor(),
                r.getSucursal().getId(), r.getSucursal().getNombre(), d.getProducto().getId(),
                d.getProducto().getNombre(), d.getEsperado(), d.getRecibido(), d.getDanado(),
                d.getMotivoDanado(), d.getDecision(), Fechas.ms(r.getFechaEnvio()));
    }
}
