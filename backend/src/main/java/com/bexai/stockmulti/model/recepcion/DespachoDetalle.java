package com.bexai.stockmulti.model.recepcion;

import com.bexai.stockmulti.model.inventario.Producto;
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

/** MODEL: tabla "despacho_detalles". Qué producto y cuántas unidades trae un despacho. */
@Entity
@Table(name = "despacho_detalles")
@Data
@NoArgsConstructor
public class DespachoDetalle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "despacho_id")
    private Despacho despacho;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @Column(nullable = false)
    private int esperado;
}
