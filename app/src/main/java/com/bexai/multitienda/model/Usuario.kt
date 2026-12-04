package com.bexai.multitienda.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Cuenta de usuario con su rol. [sucursalId] es la sucursal asignada al encargado;
 * es null para el operador (elige sucursal al entrar) y para gerencia (ve todas).
 */
@Entity
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val email: String,
    val password: String,
    val rol: Rol,
    val sucursalId: Int? = null,
)
