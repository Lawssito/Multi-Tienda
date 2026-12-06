package com.bexai.stockmulti.dto.reposicion;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.model.reposicion.EstadoReposicion;
import com.bexai.stockmulti.model.reposicion.Reposicion;

public record ReposicionDto(Long id, Long sucursalId, String sucursalNombre, Long productoId,
                            String productoNombre, int cantidad, boolean urgente, String nota, Long fecha,
                            EstadoReposicion estado, String motivoRechazo, String despachoCodigo,
                            String usuarioNombre) {
    public static ReposicionDto from(Reposicion r) {
        return new ReposicionDto(r.getId(), r.getSucursal().getId(), r.getSucursal().getNombre(),
                r.getProducto().getId(), r.getProducto().getNombre(), r.getCantidad(), r.isUrgente(),
                r.getNota(), Fechas.ms(r.getFecha()), r.getEstado(), r.getMotivoRechazo(),
                r.getDespachoCodigo(), r.getUsuario() != null ? r.getUsuario().getNombre() : null);
    }
}
