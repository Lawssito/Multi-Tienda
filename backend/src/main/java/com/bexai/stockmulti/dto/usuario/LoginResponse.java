package com.bexai.stockmulti.dto.usuario;

/**
 * Respuesta del login: el token (la app lo guarda en DataStore y lo envía en cada petición
 * como "Authorization: Bearer <token>") y los datos del usuario para decidir a qué pantallas entra.
 */
public record LoginResponse(String token, UsuarioDto usuario) {}
