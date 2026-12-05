package com.bexai.multitienda.model

/** Rol de la cuenta: define qué grafo de navegación (y qué pantallas) ve el usuario. */
enum class Rol {
    OPERADOR,
    ENCARGADO,
    GERENCIA,
    ADMINISTRADOR   // aprueba cuentas nuevas y asigna roles
}
