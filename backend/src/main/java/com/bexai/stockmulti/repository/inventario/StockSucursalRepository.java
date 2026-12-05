package com.bexai.stockmulti.repository.inventario;

import com.bexai.stockmulti.model.inventario.StockSucursal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StockSucursalRepository extends JpaRepository<StockSucursal, Long> {

    Optional<StockSucursal> findByProductoIdAndSucursalId(Long productoId, Long sucursalId);

    List<StockSucursal> findBySucursalId(Long sucursalId);

    List<StockSucursal> findByProductoId(Long productoId);

    // Stock total de un producto en todas las sucursales (consulta JPQL escrita a mano)
    @Query("SELECT COALESCE(SUM(s.cantidad), 0) FROM StockSucursal s WHERE s.producto.id = :productoId")
    int totalPorProducto(Long productoId);
}
