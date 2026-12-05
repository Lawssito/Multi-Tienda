package com.bexai.stockmulti.dto.comun;

/** Respuesta simple con un mensaje para mostrar en la app. */
public record MensajeResponse(String mensaje) {
    public static MensajeResponse of(String mensaje) {
        return new MensajeResponse(mensaje);
    }
}
