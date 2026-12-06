package com.bexai.stockmulti.dto.comun;

import java.time.Instant;

/** Las fechas viajan a la app como milisegundos (Long), igual que en los modelos de Room. */
public final class Fechas {
    private Fechas() {}

    public static Long ms(Instant instante) {
        return instante == null ? null : instante.toEpochMilli();
    }
}
