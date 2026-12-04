package com.bexai.multitienda.data.repository

import com.bexai.multitienda.model.Rol
import com.bexai.multitienda.model.Usuario

/**
 * UsuarioRepository: autentica contra las cuentas de prueba (operador, un encargado por
 * sucursal y gerencia). Cada encargado queda fijo en su sucursal ([Usuario.sucursalId]).
 * TEMPORAL: reemplazar por usuarios guardados en Room o en un servidor.
 */
class UsuarioRepository {
    private val usuarios = listOf(
        Usuario(1,"Operador Demo",
            "operador@stockmulti.com","opedemo123", Rol.OPERADOR),
        // Encargado de la Sucursal Centro (id 1 en DemoDataSeeder)
        Usuario(2,"Encargado Demo",
            "encargado@stockmulti.com","opedemo123", Rol.ENCARGADO, sucursalId = 1),
        Usuario(3,"Gerencia Demo",
            "gerencia@stockmulti.com","opedemo123", Rol.GERENCIA),
        // Encargado de la Sucursal Norte (id 2 en DemoDataSeeder)
        Usuario(4,"Encargado Norte",
            "encargado.norte@stockmulti.com","opedemo123", Rol.ENCARGADO, sucursalId = 2)

    )

    fun autenticar(email: String, password: String): Usuario? {
        return usuarios.firstOrNull { it.email.equals(email.trim(), ignoreCase = true)
                && it.password == password }
    }
}