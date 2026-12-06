package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.bexai.multitienda.model.StockSucursal
import kotlinx.coroutines.flow.Flow

/** Acceso a StockSucursal: el stock de cada producto en cada sucursal. Lo modifica solo ExistenciasRepository. */
@Dao
interface StockSucursalDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun crearSiNoExiste(fila: StockSucursal)

    @Query("UPDATE StockSucursal SET cantidad = cantidad + :delta WHERE productoId = :productoId AND sucursalId = :sucursalId")
    suspend fun sumar(productoId: Int, sucursalId: Int, delta: Int)

    @Query("SELECT cantidad FROM StockSucursal WHERE productoId = :productoId AND sucursalId = :sucursalId")
    suspend fun cantidad(productoId: Int, sucursalId: Int): Int?

    @Query("SELECT * FROM StockSucursal")
    fun listarTodos(): Flow<List<StockSucursal>>

    @Query("SELECT * FROM StockSucursal WHERE sucursalId = :sucursalId")
    fun listarPorSucursal(sucursalId: Int): Flow<List<StockSucursal>>

    @Query("SELECT COUNT(*) FROM StockSucursal")
    suspend fun contar(): Int

    // ---------- Copia local del backend ----------

    @Query("DELETE FROM StockSucursal")
    suspend fun borrarTodos()

    @Upsert
    suspend fun guardarTodos(filas: List<StockSucursal>)
}
