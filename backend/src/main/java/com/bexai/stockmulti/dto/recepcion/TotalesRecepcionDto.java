package com.bexai.stockmulti.dto.recepcion;

import java.util.List;

/** Totales de una recepción (progreso y resumen). */
public record TotalesRecepcionDto(int esperadas, int recibidas, int entran, int faltan, int sobran,
                                  int danadas, int completos, int productosFaltan, int productosSobran,
                                  int productosDanados) {
    public static TotalesRecepcionDto de(List<LineaRecepcionDto> l) {
        return new TotalesRecepcionDto(
                l.stream().mapToInt(LineaRecepcionDto::esperado).sum(),
                l.stream().mapToInt(LineaRecepcionDto::recibido).sum(),
                l.stream().mapToInt(LineaRecepcionDto::buenas).sum(),
                l.stream().mapToInt(LineaRecepcionDto::faltan).sum(),
                l.stream().mapToInt(LineaRecepcionDto::sobran).sum(),
                l.stream().mapToInt(LineaRecepcionDto::danado).sum(),
                (int) l.stream().filter(x -> x.esperado() > 0 && !x.conProblema()).count(),
                (int) l.stream().filter(x -> x.faltan() > 0).count(),
                (int) l.stream().filter(x -> x.sobran() > 0).count(),
                (int) l.stream().filter(x -> x.danado() > 0).count());
    }
}
