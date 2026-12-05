package com.bexai.stockmulti.dto.recepcion;

import com.bexai.stockmulti.model.recepcion.DecisionRecepcion;
import com.bexai.stockmulti.model.recepcion.RecepcionDetalle;

public record LineaRecepcionDto(Long detalleId, Long productoId, String nombre, String codigoBarras,
                                int esperado, int recibido, int danado, String motivoDanado, String nota,
                                DecisionRecepcion decision, int faltan, int sobran, int buenas,
                                boolean conProblema) {
    public static LineaRecepcionDto from(RecepcionDetalle d) {
        return new LineaRecepcionDto(d.getId(), d.getProducto().getId(), d.getProducto().getNombre(),
                d.getProducto().getCodigoBarras(), d.getEsperado(), d.getRecibido(), d.getDanado(),
                d.getMotivoDanado(), d.getNota(), d.getDecision(), d.faltan(), d.sobran(), d.buenas(),
                d.conProblema());
    }
}
