package com.bexai.stockmulti.dto.recepcion;

import com.bexai.stockmulti.model.recepcion.EstadoRecepcion;

import java.util.List;

public record RecepcionDto(Long id, Long despachoId, String codigo, String proveedor, String guia,
                           Long sucursalId, EstadoRecepcion estado, Long fechaInicio, Long fechaEnvio,
                           TotalesRecepcionDto totales, List<LineaRecepcionDto> lineas) {}
