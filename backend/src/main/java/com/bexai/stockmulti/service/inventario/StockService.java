package com.bexai.stockmulti.service.inventario;

import com.bexai.stockmulti.dto.inventario.StockDto;
import com.bexai.stockmulti.model.inventario.Producto;
import com.bexai.stockmulti.model.inventario.StockSucursal;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.repository.inventario.ProductoRepository;
import com.bexai.stockmulti.repository.inventario.StockSucursalRepository;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Consultas de stock: por sucursal (encargado/operador) y por producto (gerencia). */
@Service
@RequiredArgsConstructor
public class StockService {

    private final ProductoRepository productoRepository;
    private final StockSucursalRepository stockRepository;
    private final SucursalService sucursalService;
    private final ProductoService productoService;

    /** Todos los productos con su stock en la sucursal (0 si no tiene registro). */
    public List<StockDto> porSucursal(Long sucursalId) {
        Sucursal sucursal = sucursalService.buscar(sucursalId);
        Map<Long, Integer> cantidades = stockRepository.findBySucursalId(sucursalId).stream()
                .collect(Collectors.toMap(s -> s.getProducto().getId(), StockSucursal::getCantidad));
        return productoRepository.findAllByOrderByNombre().stream()
                .map(p -> dto(p, sucursal, cantidades.getOrDefault(p.getId(), 0)))
                .toList();
    }

    /** Stock de un producto en cada sucursal. */
    public List<StockDto> porProducto(Long productoId) {
        Map<Long, StockSucursal> porSucursal = stockRepository.findByProductoId(productoId).stream()
                .collect(Collectors.toMap(s -> s.getSucursal().getId(), Function.identity()));
        Producto producto = productoService.buscar(productoId);   // 404 si no existe
        return sucursalService.listar(false).stream()
                .map(s -> {
                    StockSucursal st = porSucursal.get(s.getId());
                    return dto(producto, s, st == null ? 0 : st.getCantidad());
                })
                .toList();
    }

    /** Stock de todos los productos en todas las sucursales (stock global de gerencia). */
    public List<StockDto> todo() {
        return stockRepository.findAll().stream()
                .map(s -> dto(s.getProducto(), s.getSucursal(), s.getCantidad()))
                .toList();
    }

    private StockDto dto(Producto p, Sucursal s, int cantidad) {
        return new StockDto(p.getId(), p.getNombre(), p.getCodigoBarras(), p.getCategoria(), p.getStockMinimo(),
                s.getId(), s.getNombre(), cantidad, cantidad < p.getStockMinimo());
    }
}
