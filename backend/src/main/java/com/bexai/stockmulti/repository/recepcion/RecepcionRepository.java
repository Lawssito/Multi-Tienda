package com.bexai.stockmulti.repository.recepcion;

import com.bexai.stockmulti.model.recepcion.EstadoRecepcion;
import com.bexai.stockmulti.model.recepcion.Recepcion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecepcionRepository extends JpaRepository<Recepcion, Long> {

    Optional<Recepcion> findFirstByDespachoIdAndSucursalIdAndEstado(Long despachoId, Long sucursalId,
                                                                    EstadoRecepcion estado);

    List<Recepcion> findBySucursalIdAndEstadoOrderByFechaEnvioDesc(Long sucursalId, EstadoRecepcion estado);

    List<Recepcion> findByEstadoOrderByFechaEnvioDesc(EstadoRecepcion estado);
}
