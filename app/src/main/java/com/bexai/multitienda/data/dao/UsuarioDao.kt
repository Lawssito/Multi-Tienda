package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bexai.multitienda.model.Usuario
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla usuario: login, registro, perfil y administración de cuentas. */
@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuario WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun buscarPorEmail(email: String): Usuario?

    @Query("SELECT * FROM usuario WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Usuario?

    /** Cuentas registradas que esperan aprobación (aprobado = 0), las más nuevas primero. */
    @Query("SELECT * FROM usuario WHERE aprobado = 0 ORDER BY id DESC")
    fun pendientes(): Flow<List<Usuario>>

    /** Cuentas ya aprobadas (activas y desactivadas), ordenadas por nombre. */
    @Query("SELECT * FROM usuario WHERE aprobado = 1 ORDER BY nombre")
    fun aprobados(): Flow<List<Usuario>>

    /** Cuentas con un código de recuperación pedido (el vencimiento se filtra en el ViewModel). */
    @Query("SELECT * FROM usuario WHERE codigoRecuperacion IS NOT NULL ORDER BY codigoExpira DESC")
    fun conCodigoRecuperacion(): Flow<List<Usuario>>

    @Query("SELECT COUNT(*) FROM usuario")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(usuario: Usuario): Long

    @Insert
    suspend fun insertarTodos(usuarios: List<Usuario>)

    @Update
    suspend fun actualizar(usuario: Usuario)

    @Delete
    suspend fun eliminar(usuario: Usuario)
}
