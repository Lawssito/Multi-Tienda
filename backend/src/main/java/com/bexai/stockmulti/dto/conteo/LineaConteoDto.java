package com.bexai.stockmulti.dto.conteo;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.model.conteo.ConteoDetalle;

public record LineaConteoDto(Long productoId, String nombre, String codigoBarras, int sistema,
                             Integer contado, int diferencia, boolean recontar, Long actualizado) {
    public static LineaConteoDto from(ConteoDetalle d) {
        int contado = d.getContado() == null ? 0 : d.getContado();
        return new LineaConteoDto(d.getProducto().getId(), d.getProducto().getNombre(),
                d.getProducto().getCodigoBarras(), d.getSistema(), d.getContado(),
                d.getContado() == null ? 0 : contado - d.getSistema(), d.isRecontar(),
                Fechas.ms(d.getActualizado()));
    }
}
