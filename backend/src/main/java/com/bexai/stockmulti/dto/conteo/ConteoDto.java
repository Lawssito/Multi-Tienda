package com.bexai.stockmulti.dto.conteo;

import com.bexai.stockmulti.model.conteo.Conteo;
import com.bexai.stockmulti.model.conteo.EstadoConteo;

import java.util.List;

/** Conteo con sus líneas. [contados] = productos que ya tienen cantidad. */
public record ConteoDto(Long id, Long sucursalId, String sucursalNombre, EstadoConteo estado,
                        Long fechaInicio, Long fechaEnvio, String usuarioNombre,
                        int totalProductos, int contados, List<LineaConteoDto> lineas) {}
