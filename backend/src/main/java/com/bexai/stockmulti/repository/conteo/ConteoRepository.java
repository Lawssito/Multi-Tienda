package com.bexai.stockmulti.repository.conteo;

import com.bexai.stockmulti.model.conteo.Conteo;
import com.bexai.stockmulti.model.conteo.EstadoConteo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConteoRepository extends JpaRepository<Conteo, Long> {

    Optional<Conteo> findFirstBySucursalIdAndEstado(Long sucursalId, EstadoConteo estado);

    List<Conteo> findBySucursalIdAndEstadoOrderByFechaEnvioDesc(Long sucursalId, EstadoConteo estado);

    List<Conteo> findByEstadoOrderByFechaEnvioDesc(EstadoConteo estado);

    // Último conteo enviado de la sucursal (cualquier estado menos EN_CURSO)
    Optional<Conteo> findFirstBySucursalIdAndEstadoNotOrderByFechaEnvioDesc(Long sucursalId, EstadoConteo estado);
}
