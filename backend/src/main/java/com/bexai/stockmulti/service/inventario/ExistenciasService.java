package com.bexai.stockmulti.service.inventario;

import com.bexai.stockmulti.model.inventario.Movimiento;
import com.bexai.stockmulti.model.inventario.Producto;
import com.bexai.stockmulti.model.inventario.StockSucursal;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.inventario.MovimientoRepository;
import com.bexai.stockmulti.repository.inventario.StockSucursalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * ÚNICO lugar donde cambia el stock. Todo (entrada, salida, ajuste, conteo, recepción)
 * pasa por registrar(): actualiza StockSucursal y guarda el Movimiento en la misma transacción.
 */
@Service
@RequiredArgsConstructor
public class ExistenciasService {

    private final StockSucursalRepository stockRepository;
    private final MovimientoRepository movimientoRepository;

    /** Stock de un producto en una sucursal (0 si nunca ha tenido). */
    public int cantidad(Long productoId, Long sucursalId) {
        return stockRepository.findByProductoIdAndSucursalId(productoId, sucursalId)
                .map(StockSucursal::getCantidad)
                .orElse(0);
    }

    /**
     * Registra un movimiento y aplica su efecto en el stock.
     * ENTRADA suma, SALIDA resta (no puede quedar negativo), AJUSTE deja el stock en [cantidad].
     */
    @Transactional
    public Movimiento registrar(Producto producto, Sucursal sucursal, Usuario usuario,
                                TipoMovimiento tipo, int cantidad, String motivo) {
        StockSucursal stock = stockRepository.findByProductoIdAndSucursalId(producto.getId(), sucursal.getId())
                .orElseGet(() -> new StockSucursal(producto, sucursal, 0));
        int antes = stock.getCantidad();
        int despues = switch (tipo) {
            case ENTRADA -> antes + cantidad;
            case SALIDA -> antes - cantidad;
            case AJUSTE -> cantidad;
        };
        if (despues < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Stock insuficiente de " + producto.getNombre() + ": hay " + antes);
        }
        stock.setCantidad(despues);
        stockRepository.save(stock);

        Movimiento m = new Movimiento();
        m.setProducto(producto);
        m.setSucursal(sucursal);
        m.setUsuario(usuario);
        m.setTipo(tipo);
        m.setCantidad(cantidad);
        m.setMotivo(motivo);
        m.setStockAnterior(antes);
        m.setStockPosterior(despues);
        return movimientoRepository.save(m);
    }

    /** Suma (o resta, con delta negativo) unidades sin crear movimiento. Lo usan las correcciones. */
    @Transactional
    public int aplicarDelta(Producto producto, Sucursal sucursal, int delta) {
        StockSucursal stock = stockRepository.findByProductoIdAndSucursalId(producto.getId(), sucursal.getId())
                .orElseGet(() -> new StockSucursal(producto, sucursal, 0));
        int nuevo = stock.getCantidad() + delta;
        if (nuevo < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Stock insuficiente de " + producto.getNombre() + ": hay " + stock.getCantidad());
        }
        stock.setCantidad(nuevo);
        stockRepository.save(stock);
        return nuevo;
    }
}
