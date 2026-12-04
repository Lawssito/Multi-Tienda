package com.bexai.stockmulti.config;

import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.usuario.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Se ejecuta ANTES de cada controller de /api/** (menos /api/auth/**).
 * Lee el header "Authorization: Bearer <token>", valida el token y deja el id y el rol
 * del usuario en la petición, para que el controller los reciba con @RequestAttribute.
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USUARIO_ID = "usuarioId";
    public static final String ATTR_ROL = "rol";

    private final JwtService jwtService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Falta el token de sesión");
        }
        try {
            Claims datos = jwtService.validar(header.substring(7));
            request.setAttribute(ATTR_USUARIO_ID, Long.valueOf(datos.getSubject()));
            request.setAttribute(ATTR_ROL, Rol.valueOf(datos.get("rol", String.class)));
            return true;   // continúa hacia el controller
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Sesión inválida o vencida, vuelve a iniciar sesión");
        }
    }
}
