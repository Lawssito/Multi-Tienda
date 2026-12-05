package com.bexai.stockmulti.repository.reposicion;

import com.bexai.stockmulti.model.reposicion.EstadoReposicion;
import com.bexai.stockmulti.model.reposicion.Reposicion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReposicionRepository extends JpaRepository<Reposicion, Long> {

    @Query("""
            SELECT r FROM Reposicion r
            WHERE (:sucursalId IS NULL OR r.sucursal.id = :sucursalId)
              AND (:estado IS NULL OR r.estado = :estado)
            ORDER BY r.fecha DESC
            """)
    List<Reposicion> buscar(Long sucursalId, EstadoReposicion estado);
}
