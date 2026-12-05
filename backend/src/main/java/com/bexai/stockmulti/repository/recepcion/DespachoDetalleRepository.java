package com.bexai.stockmulti.repository.recepcion;

import com.bexai.stockmulti.model.recepcion.DespachoDetalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DespachoDetalleRepository extends JpaRepository<DespachoDetalle, Long> {

    List<DespachoDetalle> findByDespachoId(Long despachoId);
}
