package com.bexai.stockmulti.repository.reposicion;

import com.bexai.stockmulti.model.reposicion.AlertaRevisada;
import org.springframework.data.jpa.repository.JpaRepository;

/** La clave primaria es un String (la clave de la alerta, ej: "MIN:3:1"). */
public interface AlertaRevisadaRepository extends JpaRepository<AlertaRevisada, String> {
}
