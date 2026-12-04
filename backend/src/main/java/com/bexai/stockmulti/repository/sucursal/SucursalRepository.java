package com.bexai.stockmulti.repository.sucursal;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * REPOSITORY: acceso a la base de datos.
 * Es una interfaz: Spring Data JPA genera la implementación sola.
 * JpaRepository<Sucursal, Long> ya trae findAll, findById, save, delete, etc.
 */
public interface SucursalRepository extends JpaRepository<Sucursal, Long> {

    // Spring arma el SQL a partir del nombre del método:
    // SELECT * FROM sucursales WHERE activa = true
    List<Sucursal> findByActivaTrue();

    // SELECT count(*) > 0 FROM sucursales WHERE lower(nombre) = lower(?)
    boolean existsByNombreIgnoreCase(String nombre);

    Optional<Sucursal> findByNombreIgnoreCase(String nombre);
}
