package com.bexai.stockmulti.model.reposicion;

import com.bexai.stockmulti.model.inventario.Producto;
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
 * MODEL: tabla "reposiciones". Pedido que el encargado declara a gerencia cuando un producto
 * de su sucursal está bajo el mínimo. Gerencia lo aprueba (genera un despacho) o lo rechaza.
 */
@Entity
@Table(name = "reposiciones")
@Data
@NoArgsConstructor
public class Reposicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;   // encargado que la declaró

    @Column(nullable = false)
    private int cantidad;

    @Column(nullable = false)
    private boolean urgente;

    @Column(length = 200)
    private String nota;

    @Column(nullable = false)
    private Instant fecha = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoReposicion estado = EstadoReposicion.PENDIENTE;

    @Column(name = "motivo_rechazo", length = 200)
    private String motivoRechazo;

    @Column(name = "despacho_codigo", length = 20)
    private String despachoCodigo;
}
