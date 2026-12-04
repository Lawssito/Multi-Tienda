package com.bexai.stockmulti.model.reposicion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MODEL: tabla "alertas_revisadas". Marca de gerencia sobre una alerta calculada
 * (bajo mínimo, descalce de conteo o incidencia de caja). [clave] la identifica, ej: "MIN:3:1".
 */
@Entity
@Table(name = "alertas_revisadas")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertaRevisada {

    @Id
    @Column(length = 60)
    private String clave;

    @Column(nullable = false)
    private Instant fecha;

    @Column(length = 200)
    private String nota;
}
