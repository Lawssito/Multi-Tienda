package com.bexai.stockmulti.repository.recepcion;

import com.bexai.stockmulti.model.recepcion.EstadoRecepcion;
import com.bexai.stockmulti.model.recepcion.RecepcionDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RecepcionDetalleRepository extends JpaRepository<RecepcionDetalle, Long> {

    List<RecepcionDetalle> findByRecepcionIdOrderByProductoNombre(Long recepcionId);

    Optional<RecepcionDetalle> findByRecepcionIdAndProductoId(Long recepcionId, Long productoId);

    // Líneas con problema de cajas ya revisadas (incidencias para gerencia)
    @Query("""
            SELECT d FROM RecepcionDetalle d
            WHERE d.recepcion.estado = com.bexai.stockmulti.model.recepcion.EstadoRecepcion.REVISADA
              AND (d.recibido <> d.esperado OR d.danado > 0)
            ORDER BY d.recepcion.fechaEnvio DESC
            """)
    List<RecepcionDetalle> incidencias();
}
