package com.bexai.stockmulti.dto.recepcion;

/** Resultado de una lectura: la línea actualizada y si el producto no venía en la caja. */
public record LecturaRecepcionDto(LineaRecepcionDto linea, boolean noEsperado) {}
