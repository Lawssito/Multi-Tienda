package com.bexai.stockmulti.dto.recepcion;

public record LineaDespachoDto(Long productoId, String nombre, String codigoBarras, int esperado) {}
