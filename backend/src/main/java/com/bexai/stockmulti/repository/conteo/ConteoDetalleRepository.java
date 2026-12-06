package com.bexai.stockmulti.repository.conteo;

import com.bexai.stockmulti.model.conteo.ConteoDetalle;
import com.bexai.stockmulti.model.conteo.EstadoConteo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ConteoDetalleRepository extends JpaRepository<ConteoDetalle, Long> {

    List<ConteoDetalle> findByConteoIdOrderByProductoNombre(Long conteoId);

    Optional<ConteoDetalle> findByConteoIdAndProductoId(Long conteoId, Long productoId);

    // Diferencias de todos los conteos ya enviados (para las alertas de gerencia)
    @Query("""
            SELECT d FROM ConteoDetalle d
            WHERE d.conteo.estado <> com.bexai.stockmulti.model.conteo.EstadoConteo.EN_CURSO
              AND d.contado IS NOT NULL AND d.contado <> d.sistema
            ORDER BY d.conteo.fechaEnvio DESC
            """)
    List<ConteoDetalle> descalces();
}
