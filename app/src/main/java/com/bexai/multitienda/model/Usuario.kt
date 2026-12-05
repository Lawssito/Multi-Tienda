package com.bexai.multitienda.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cuenta de usuario con su rol (tabla "usuario" en Room).
 *
 * - [password] guarda el HASH SHA-256 de la contraseña, nunca el texto (ver util/Seguridad).
 * - [sucursalId] es la sucursal asignada al encargado; null para operador, gerencia y admin.
 * - [aprobado] = false: cuenta recién registrada que espera la aprobación del administrador.
 * - [activo] = false: cuenta aprobada que el administrador desactivó (no puede entrar).
 * - [codigoRecuperacion] y [codigoExpira]: código de 6 dígitos para recuperar la contraseña.
 */
@Entity(indices = [Index(value = ["email"], unique = true)])
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val email: String,
    val password: String,
    val rol: Rol,
    val sucursalId: Int? = null,
    val telefono: String? = null,
    val aprobado: Boolean = true,
    val activo: Boolean = true,
    val codigoRecuperacion: String? = null,
    val codigoExpira: Long? = null
)
