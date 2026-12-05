package com.bexai.stockmulti.dto.inventario;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Crear o editar un producto (gerencia/administrador). */
public record ProductoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String nombre,

        @NotBlank(message = "El código de barras es obligatorio")
        @Pattern(regexp = "^[0-9]{8,14}$", message = "El código debe tener entre 8 y 14 dígitos")
        String codigoBarras,

        @Size(max = 50, message = "La categoría no puede superar 50 caracteres")
        String categoria,

        @NotNull(message = "El stock mínimo es obligatorio")
        @Min(value = 0, message = "El stock mínimo no puede ser negativo")
        Integer stockMinimo
) {}
