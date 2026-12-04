package com.bexai.stockmulti.model.conteo;

import com.bexai.stockmulti.model.inventario.Producto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MODEL: tabla "conteo_detalles". Una línea por producto del conteo.
 * [sistema] es el stock congelado al iniciar; [contado] es null hasta que se cuenta.
 */
@Entity
@Table(name = "conteo_detalles",
        uniqueConstraints = @UniqueConstraint(columnNames = {"conteo_id", "producto_id"}))
@Data
@NoArgsConstructor
public class ConteoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "conteo_id")
    private Conteo conteo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false)
    private int sistema;

    private Integer contado;

    // Marcado para volver a contar
    @Column(nullable = false)
    private boolean recontar = false;

    private Instant actualizado;
}
