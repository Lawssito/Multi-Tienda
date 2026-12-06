package com.bexai.stockmulti.model.inventario;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MODEL: tabla "movimientos". Historial de cada cambio de stock en una sucursal.
 * Guarda el stock antes y después, así se puede deshacer o corregir sin perder la cuenta.
 */
@Entity
@Table(name = "movimientos")
@Data
@NoArgsConstructor
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    // Quién lo registró (null en movimientos automáticos o de datos demo)
    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimiento tipo;

    // ENTRADA/SALIDA: unidades movidas. AJUSTE: nuevo total.
    @Column(nullable = false)
    private int cantidad;

    @Column(length = 150)
    private String motivo;

    @Column(name = "stock_anterior", nullable = false)
    private int stockAnterior;

    @Column(name = "stock_posterior", nullable = false)
    private int stockPosterior;

    @Column(name = "fecha_hora", nullable = false)
    private Instant fechaHora = Instant.now();

    /** Cuánto cambió el stock con este movimiento (positivo suma, negativo resta). */
    public int delta() {
        return stockPosterior - stockAnterior;
    }
}
