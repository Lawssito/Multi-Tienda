package com.bexai.stockmulti.repository.inventario;

import com.bexai.stockmulti.model.inventario.Movimiento;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    /**
     * Historial con filtros opcionales: si sucursal, producto o tipo llegan null, ese filtro no se aplica.
     * Las fechas siempre llegan (el servicio pone un rango amplio si no se indican).
     * Ordenado del más reciente al más antiguo.
     */
    @Query("""
            SELECT m FROM Movimiento m
            WHERE (:sucursalId IS NULL OR m.sucursal.id = :sucursalId)
              AND (:productoId IS NULL OR m.producto.id = :productoId)
              AND (:tipo IS NULL OR m.tipo = :tipo)
              AND m.fechaHora >= :desde
              AND m.fechaHora < :hasta
            ORDER BY m.fechaHora DESC
            """)
    List<Movimiento> buscar(Long sucursalId, Long productoId, TipoMovimiento tipo,
                            Instant desde, Instant hasta, Pageable pagina);

    List<Movimiento> findBySucursalIdAndFechaHoraGreaterThanEqual(Long sucursalId, Instant desde);
}
