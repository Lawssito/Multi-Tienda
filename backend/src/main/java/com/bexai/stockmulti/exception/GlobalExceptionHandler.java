package com.bexai.stockmulti.exception;

import com.bexai.stockmulti.dto.comun.ErrorResponse;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejo centralizado de excepciones: convierte los errores en un JSON ErrorResponse
 * con el código HTTP correcto, en vez de la página de error por defecto.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Falla una validación (@NotBlank, @Size...) -> 400 con el error de cada campo
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errores.put(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Datos inválidos", errores));
    }

    // Errores lanzados por los services (404 no encontrado, 409 duplicado, etc.)
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> estado(ResponseStatusException ex) {
        int status = ex.getStatusCode().value();
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(status, ex.getReason(), Map.of()));
    }

    // El JSON enviado está mal formado -> 400
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> jsonInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "El cuerpo de la petición no es un JSON válido", Map.of()));
    }

    // La ruta no existe (ej: /api/sucursalez) -> 404
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> rutaNoExiste(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(404, "Ruta no encontrada: /" + ex.getResourcePath(), Map.of()));
    }

    // Se viola una regla de la BD (ej: borrar una sucursal que tiene usuarios asignados) -> 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integridad(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(409,
                        "No se puede completar: hay datos relacionados (usuarios, stock, movimientos u otros registros que lo usan)",
                        Map.of()));
    }

    // Parámetro con tipo incorrecto (ej: /api/sucursales/abc cuando se espera un número) -> 400
    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<ErrorResponse> tipoIncorrecto(TypeMismatchException ex) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Valor inválido para " + ex.getPropertyName(), Map.of()));
    }

    // Cualquier otro error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> general(Exception ex) {
        // Errores propios de Spring MVC (método no permitido 405, falta un parámetro 400...)
        // ya traen su código HTTP: se respeta en vez de responder 500.
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            int status = springError.getStatusCode().value();
            return ResponseEntity.status(status)
                    .body(ErrorResponse.of(status, ex.getMessage(), Map.of()));
        }
        // Error inesperado de verdad -> 500
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "Error interno: " + ex.getMessage(), Map.of()));
    }
}
