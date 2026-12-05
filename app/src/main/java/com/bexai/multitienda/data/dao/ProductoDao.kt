package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.bexai.multitienda.model.Producto
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla producto: catálogo, búsqueda por código de barras y stock total. */
@Dao
interface ProductoDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(producto: Producto)

    @Query("SELECT * FROM producto WHERE codigoBarras = :codigo LIMIT 1")
    suspend fun buscarPorCodigo(codigo: String): Producto?

    // delta positivo suma stock, negativo resta
    @Query("UPDATE producto SET stock = stock + :delta WHERE id = :id")
    suspend fun sumarStock(id: Int, delta: Int)

    @Query("SELECT * FROM producto ORDER BY nombre")
    fun listar(): Flow<List<Producto>>

    @Query("UPDATE producto SET stockMinimo = :minimo WHERE id = :id")
    suspend fun actualizarMinimo(id: Int, minimo: Int)

    // ---------- Copia local del backend ----------

    @Query("SELECT * FROM producto WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Producto?

    /** Inserta o actualiza sin borrar la fila (un REPLACE borraría en cascada su stock y movimientos). */
    @Upsert
    suspend fun guardarTodos(productos: List<Producto>)

    @Upsert
    suspend fun guardar(producto: Producto)

    @Query("UPDATE producto SET stock = :stock WHERE id = :id")
    suspend fun fijarStock(id: Int, stock: Int)

    /** Borra los productos que ya no existen en el backend. */
    @Query("DELETE FROM producto WHERE id NOT IN (:ids)")
    suspend fun borrarExcepto(ids: List<Int>)

    @Query("SELECT id FROM producto")
    suspend fun ids(): List<Int>
}
