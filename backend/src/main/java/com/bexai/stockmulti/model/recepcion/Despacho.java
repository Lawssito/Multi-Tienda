package com.bexai.stockmulti.model.recepcion;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** MODEL: tabla "despachos". Una caja/envío hacia una sucursal; su QR contiene el código (DSP-0042). */
@Entity
@Table(name = "despachos")
@Data
@NoArgsConstructor
public class Despacho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 80)
    private String proveedor;

    @Column(length = 30)
    private String guia;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;   // sucursal destino

    @Column(name = "fecha_creacion", nullable = false)
    private Instant fechaCreacion = Instant.now();
}
