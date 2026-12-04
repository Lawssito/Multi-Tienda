package com.bexai.stockmulti.dto.comun;

/**
 * Respuesta simple con un mensaje. En recuperación de contraseña también trae el código
 * (modo demo: en un sistema real el código se enviaría por correo y no se devolvería aquí).
 */
public record MensajeResponse(String mensaje, String codigo) {
    public static MensajeResponse of(String mensaje) {
        return new MensajeResponse(mensaje, null);
    }
}
