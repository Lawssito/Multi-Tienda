package com.bexai.stockmulti.dto.conteo;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.model.conteo.ConteoDetalle;
import com.bexai.stockmulti.model.inventario.Producto;

/** Producto de un conteo enviado cuyo contado no coincide con el sistema (alerta de gerencia). */
public record DescalceDto(Long conteoId, Long sucursalId, String sucursalNombre, Long productoId,
                          String nombre, int sistema, int contado, Long fecha) {
    public static DescalceDto from(ConteoDetalle d) {
        return new DescalceDto(d.getConteo().getId(), d.getConteo().getSucursal().getId(),
                d.getConteo().getSucursal().getNombre(), d.getProducto().getId(), d.getProducto().getNombre(),
                d.getSistema(), d.getContado(), Fechas.ms(d.getConteo().getFechaEnvio()));
    }
}
