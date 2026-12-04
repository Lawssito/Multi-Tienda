package com.bexai.stockmulti.repository.usuario;

import com.bexai.stockmulti.model.usuario.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** REPOSITORY de usuarios. Las consultas se generan a partir del nombre del método. */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    // Cuentas registradas que esperan aprobación del administrador
    List<Usuario> findByActivoFalse();
}
