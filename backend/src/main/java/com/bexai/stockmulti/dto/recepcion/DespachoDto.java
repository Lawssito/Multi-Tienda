package com.bexai.stockmulti.dto.recepcion;

import com.bexai.stockmulti.model.recepcion.Despacho;
import java.util.List;

/** Despacho (caja) con sus líneas y totales: productos distintos y unidades. */
public record DespachoDto(Long id, String codigo, String proveedor, String guia, Long sucursalId,
                          String sucursalNombre, Long fechaCreacion, int productos, int unidades,
                          List<LineaDespachoDto> lineas) {}
