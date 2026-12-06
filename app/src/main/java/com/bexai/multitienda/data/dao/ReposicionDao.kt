package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bexai.multitienda.model.Reposicion
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla Reposicion: pedidos de reposición del encargado y su resolución por Gerencia. */
@Dao
interface ReposicionDao {
    @Insert
    suspend fun insertar(reposicion: Reposicion): Long

    @Query("SELECT * FROM Reposicion ORDER BY fecha DESC")
    fun todas(): Flow<List<Reposicion>>

    // Reposiciones de una sucursal (el filtro lo hace SQLite, no la app)
    @Query("SELECT * FROM Reposicion WHERE sucursalId = :sucursalId ORDER BY fecha DESC")
    fun porSucursal(sucursalId: Int): Flow<List<Reposicion>>

    // ---------- Copia local de las reposiciones del backend ----------

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(reposicion: Reposicion)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodas(reposiciones: List<Reposicion>)

    @Query("DELETE FROM Reposicion WHERE id = :id")
    suspend fun eliminar(id: Int)

    // Quita las que el backend ya no tiene (sucursalId = null: de todas las sucursales)
    @Query("DELETE FROM Reposicion WHERE (:sucursalId IS NULL OR sucursalId = :sucursalId) AND id NOT IN (:vigentes)")
    suspend fun borrarExcepto(sucursalId: Int?, vigentes: List<Int>)
}
