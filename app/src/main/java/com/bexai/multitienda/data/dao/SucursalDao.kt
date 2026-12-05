package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.bexai.multitienda.model.Sucursal
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla sucursales: listar, registrar y activar o desactivar tiendas. */
@Dao
interface SucursalDao {
    @Insert
    suspend fun insertar(sucursal: Sucursal): Long

    @Query("SELECT * FROM sucursales ORDER BY nombre")
    fun listar(): Flow<List<Sucursal>>

    @Query("UPDATE sucursales SET activa = :activa WHERE id = :id")
    suspend fun actualizarActiva(id: Int, activa: Boolean)

    @Query("SELECT * FROM sucursales WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Sucursal?

    @Query("SELECT COUNT(*) FROM sucursales")
    suspend fun contar(): Int

    // ---------- Copia local del backend ----------

    @Query("SELECT * FROM sucursales")
    suspend fun todas(): List<Sucursal>

    /** Inserta o actualiza (sin borrar): mantiene los mismos id que el backend. */
    @Upsert
    suspend fun guardarTodas(sucursales: List<Sucursal>)

    @Upsert
    suspend fun guardar(sucursal: Sucursal)

    /** Borra las sucursales que ya no existen en el backend. */
    @Query("DELETE FROM sucursales WHERE id NOT IN (:ids)")
    suspend fun borrarExcepto(ids: List<Int>)
}
