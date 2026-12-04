package com.bexai.stockmulti.service.inventario;

import com.bexai.stockmulti.dto.inventario.ProductoDto;
import com.bexai.stockmulti.dto.inventario.ProductoRequest;
import com.bexai.stockmulti.exception.GlobalExceptionHandler;
import com.bexai.stockmulti.model.inventario.Producto;
import com.bexai.stockmulti.repository.inventario.ProductoRepository;
import com.bexai.stockmulti.repository.inventario.StockSucursalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** SERVICE del catálogo de productos. */
@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final StockSucursalRepository stockRepository;

    public List<ProductoDto> listar(String q) {
        List<Producto> productos = (q == null || q.isBlank())
                ? productoRepository.findAllByOrderByNombre()
                : productoRepository
                    .findByNombreContainingIgnoreCaseOrCodigoBarrasContainingOrCategoriaContainingIgnoreCaseOrderByNombre(
                        q.trim(), q.trim(), q.trim());
        return productos.stream().map(this::dto).toList();
    }

    public Producto buscar(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto " + id + " no encontrado"));
    }

    public Producto buscarPorCodigo(String codigo) {
        return productoRepository.findByCodigoBarras(codigo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un producto con el código " + codigo));
    }

    public ProductoDto dto(Producto p) {
        return ProductoDto.from(p, stockRepository.totalPorProducto(p.getId()));
    }

    @Transactional
    public ProductoDto crear(ProductoRequest req) {
        if (productoRepository.existsByCodigoBarras(req.codigoBarras())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un producto con ese código de barras");
        }
        Producto p = new Producto();
        copiar(req, p);
        return dto(productoRepository.save(p));
    }

    @Transactional
    public ProductoDto actualizar(Long id, ProductoRequest req) {
        Producto p = buscar(id);
        productoRepository.findByCodigoBarras(req.codigoBarras())
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese código ya lo usa " + otro.getNombre());
                });
        copiar(req, p);
        return dto(productoRepository.save(p));
    }

    @Transactional
    public void eliminar(Long id) {
        // Si tiene stock o movimientos, la BD lo impide y el GlobalExceptionHandler responde 409
        productoRepository.delete(buscar(id));
        productoRepository.flush();
    }

    private void copiar(ProductoRequest req, Producto p) {
        p.setNombre(req.nombre().trim());
        p.setCodigoBarras(req.codigoBarras().trim());
        p.setCategoria(req.categoria() == null ? null : req.categoria().trim());
        p.setStockMinimo(req.stockMinimo());
    }
}
