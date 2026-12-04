package com.bexai.stockmulti.dto.reposicion;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.model.reposicion.AlertaRevisada;

public record AlertaRevisadaDto(String clave, Long fecha, String nota) {
    public static AlertaRevisadaDto from(AlertaRevisada a) {
        return new AlertaRevisadaDto(a.getClave(), Fechas.ms(a.getFecha()), a.getNota());
    }
}
