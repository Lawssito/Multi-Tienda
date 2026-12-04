package com.bexai.stockmulti.repository.inventario;

import com.bexai.stockmulti.model.inventario.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    Optional<Producto> findByCodigoBarras(String codigoBarras);

    boolean existsByCodigoBarras(String codigoBarras);

    // Búsqueda por nombre, código o categoría (pantalla "Stock" del encargado)
    List<Producto> findByNombreContainingIgnoreCaseOrCodigoBarrasContainingOrCategoriaContainingIgnoreCaseOrderByNombre(
            String nombre, String codigo, String categoria);

    List<Producto> findAllByOrderByNombre();
}
