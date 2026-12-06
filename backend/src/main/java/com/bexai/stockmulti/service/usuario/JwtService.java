package com.bexai.stockmulti.service.usuario;

import com.bexai.stockmulti.model.usuario.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Genera y valida el token JWT de la sesión.
 * El token lleva dentro el id del usuario (subject) y su rol, firmado con una clave secreta:
 * si alguien lo modifica, la firma deja de calzar y el token se rechaza.
 */
@Service
public class JwtService {

    private final SecretKey clave;
    private final long expiracionMs;

    // @Value lee los valores de application.yaml (app.jwt.secret y app.jwt.expiracion-horas)
    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.expiracion-horas}") long horas) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.expiracionMs = horas * 60 * 60 * 1000;
    }

    public String generar(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("rol", usuario.getRol().name())
                .claim("email", usuario.getEmail())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(clave)
                .compact();
    }

    /** Devuelve los datos del token. Lanza JwtException si está vencido, mal formado o alterado. */
    public Claims validar(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
