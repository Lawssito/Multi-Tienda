package com.bexai.stockmulti.config;

import com.bexai.stockmulti.model.usuario.Rol;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;

/** Revisa que el rol del usuario logueado esté entre los permitidos para una acción. */
public final class Permisos {

    private Permisos() {}

    public static void exigir(Rol rolActual, Rol... permitidos) {
        if (!Arrays.asList(permitidos).contains(rolActual)) {
            // 403 Forbidden: hay sesión, pero el rol no tiene permiso
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Tu rol (" + rolActual + ") no tiene permiso para esta acción");
        }
    }
}
