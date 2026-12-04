package com.bexai.stockmulti.repository.recepcion;

import com.bexai.stockmulti.model.recepcion.Despacho;
import com.bexai.stockmulti.model.recepcion.EstadoRecepcion;
import com.bexai.stockmulti.model.recepcion.Recepcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DespachoRepository extends JpaRepository<Despacho, Long> {

    Optional<Despacho> findByCodigoIgnoreCase(String codigo);

    Optional<Despacho> findFirstByOrderByCodigoDesc();

    // Despachos que todavía no se reciben: ninguna recepción ENVIADA o REVISADA
    @Query("""
            SELECT d FROM Despacho d
            WHERE (:sucursalId IS NULL OR d.sucursal.id = :sucursalId)
              AND NOT EXISTS (
                SELECT 1 FROM Recepcion r WHERE r.despacho = d
                  AND r.estado IN (com.bexai.stockmulti.model.recepcion.EstadoRecepcion.ENVIADA,
                                   com.bexai.stockmulti.model.recepcion.EstadoRecepcion.REVISADA))
            ORDER BY d.fechaCreacion DESC
            """)
    List<Despacho> pendientes(Long sucursalId);
}
