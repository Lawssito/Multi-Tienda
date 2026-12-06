package com.bexai.stockmulti.dto.comun;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO (Data Transfer Object): lo que viaja como JSON entre el backend y la app.
 * Este se devuelve cuando algo falla, siempre con el mismo formato,
 * para que la app pueda mostrar el mensaje al usuario.
 *
 * Ejemplo:
 * { "status": 400, "mensaje": "Datos inválidos",
 *   "errores": { "nombre": "El nombre es obligatorio" }, "fecha": "..." }
 */
public record ErrorResponse(
        int status,
        String mensaje,
        Map<String, String> errores,
        LocalDateTime fecha
) {
    public static ErrorResponse of(int status, String mensaje, Map<String, String> errores) {
        return new ErrorResponse(status, mensaje, errores, LocalDateTime.now());
    }
}
