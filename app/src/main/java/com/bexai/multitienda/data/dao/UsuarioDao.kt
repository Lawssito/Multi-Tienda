package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.bexai.multitienda.model.Usuario
import kotlinx.coroutines.flow.Flow

/** Tabla usuario en Room: copia local (caché) de las cuentas del backend y cuentas demo sin conexión. */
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

    @Query("SELECT * FROM usuario")
    suspend fun todos(): List<Usuario>

    @Query("DELETE FROM usuario")
    suspend fun borrarTodos()

    /** Guarda la copia local de un usuario del backend: si ya existe (mismo id o correo) lo reemplaza. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(usuario: Usuario)

    @Insert
    suspend fun insertar(usuario: Usuario): Long

    @Insert
    suspend fun insertarTodos(usuarios: List<Usuario>)

    @Update
    suspend fun actualizar(usuario: Usuario)

    @Delete
    suspend fun eliminar(usuario: Usuario)
}
