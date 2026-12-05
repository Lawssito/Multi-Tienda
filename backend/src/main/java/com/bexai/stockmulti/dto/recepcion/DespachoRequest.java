package com.bexai.stockmulti.dto.recepcion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Crear un despacho hacia una sucursal (gerencia). El código DSP-NNNN se genera solo. */
public record DespachoRequest(
        @NotNull(message = "La sucursal es obligatoria") Long sucursalId,
        @NotBlank(message = "El proveedor es obligatorio")
        @Size(max = 80, message = "El proveedor no puede superar 80 caracteres") String proveedor,
        @Size(max = 30, message = "La guía no puede superar 30 caracteres") String guia,
        @NotEmpty(message = "El despacho debe traer al menos un producto") List<@Valid Linea> lineas
) {
    public record Linea(
            @NotNull(message = "El producto es obligatorio") Long productoId,
            @NotNull(message = "La cantidad esperada es obligatoria")
            @Min(value = 1, message = "La cantidad esperada debe ser al menos 1") Integer esperado
    ) {}
}
