package com.bexai.multitienda.service.dto

import com.bexai.multitienda.model.Rol

/*
 * DTO: la forma del JSON que viaja entre la app y el backend.
 * Los nombres de los campos son IGUALES a los records del backend (dto/usuario y dto/comun),
 * porque Gson los empareja por nombre. Si el JSON trae campos de más, Gson los ignora.
 */

// ---------- Lo que se ENVÍA ----------

// POST /api/auth/login
data class LoginRequest(val email: String, val password: String)

// POST /api/auth/registro
data class RegistroRequest(val nombre: String, val email: String, val telefono: String, val password: String)

// POST /api/auth/recuperar
data class EmailRequest(val email: String)

// POST /api/auth/restablecer
data class RestablecerRequest(val email: String, val codigo: String, val nuevaPassword: String)

// PUT /api/usuarios/me
data class PerfilRequest(val nombre: String, val telefono: String)

// PUT /api/usuarios/me/password
data class CambiarPasswordRequest(val actual: String, val nueva: String)

// PUT /api/usuarios/{id}/acceso (solo administrador)
data class AccesoRequest(val rol: Rol, val sucursalId: Long?, val activo: Boolean)

// ---------- Lo que se RECIBE ----------

// Respuesta del login: { "token": "...", "usuario": { ... } }
data class LoginResponse(val token: String, val usuario: UsuarioDto)

data class UsuarioDto(
    val id: Long,              // en Java es Long
    val nombre: String,
    val email: String,
    val telefono: String?,     // ? porque puede venir null
    val rol: Rol,              // Gson convierte "OPERADOR" al enum
    val aprobado: Boolean,     // false = pendiente de aprobación
    val activo: Boolean,       // false = desactivada
    val sucursalId: Long?,
    val sucursalNombre: String?
)

// GET /api/usuarios/recuperaciones: código que el administrador entrega al usuario
data class RecuperacionDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val codigo: String,
    val segundosRestantes: Long
)

// Respuesta simple: { "mensaje": "..." }
data class MensajeResponse(val mensaje: String)

// Formato de error del backend: { "status": 400, "mensaje": "...", "errores": {...} }
data class ErrorResponse(val status: Int, val mensaje: String, val errores: Map<String, String>?)
