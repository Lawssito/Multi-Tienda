package com.bexai.multitienda.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import com.bexai.multitienda.model.Despacho
import com.bexai.multitienda.model.DespachoDetalle
import com.bexai.multitienda.model.DespachoPendiente
import com.bexai.multitienda.model.ResumenDespacho

/** Acceso a Despacho y DespachoDetalle: las cajas que se envían a una sucursal y lo que traen. */
@Dao
interface DespachoDao {
    @Insert
    suspend fun insertar(despacho: Despacho): Long

    @Insert
    suspend fun insertarDetalle(detalle: DespachoDetalle)

    // El QR se compara sin distinguir mayúsculas ni espacios sobrantes
    @Query("SELECT * FROM Despacho WHERE UPPER(codigo) = UPPER(:codigo) LIMIT 1")
    suspend fun buscarPorCodigo(codigo: String): Despacho?

    @Query("SELECT * FROM Despacho WHERE id = :id")
    suspend fun buscar(id: Int): Despacho?

    @Query("SELECT * FROM DespachoDetalle WHERE despachoId = :despachoId")
    suspend fun detalles(despachoId: Int): List<DespachoDetalle>

    @Query("""
        SELECT COUNT(*) AS productos, COALESCE(SUM(esperado), 0) AS unidades
        FROM DespachoDetalle WHERE despachoId = :despachoId
    """)
    suspend fun resumen(despachoId: Int): ResumenDespacho

    // Código del último despacho creado (para generar el siguiente DSP-00NN)
    @Query("SELECT codigo FROM Despacho ORDER BY id DESC LIMIT 1")
    suspend fun ultimoCodigo(): String?

    /**
     * Líneas de despachos pendientes: el despacho no tiene ninguna recepción ENVIADA o REVISADA
     * (una recepción EN_CURSO todavía no suma stock, así que sigue pendiente). Más reciente primero.
     */
    @Query("""
        SELECT d.id AS despachoId, d.codigo AS codigo, dd.productoId AS productoId, d.sucursalId AS sucursalId
        FROM Despacho d
        INNER JOIN DespachoDetalle dd ON dd.despachoId = d.id
        WHERE NOT EXISTS (
            SELECT 1 FROM Recepcion r WHERE r.despachoId = d.id AND r.estado IN ('ENVIADA', 'REVISADA')
        )
        ORDER BY d.id DESC
    """)
    fun pendientes(): Flow<List<DespachoPendiente>>

    @Query("SELECT COUNT(*) FROM Despacho")
    suspend fun contar(): Int

    // ---------- Copia local de los despachos del backend ----------

    /** Inserta o actualiza sin borrar la fila (un REPLACE borraría en cascada sus recepciones). */
    @Upsert
    suspend fun guardar(despacho: Despacho)

    // Un despacho viejo con el mismo código (por ejemplo de los datos de prueba) se quita
    @Query("DELETE FROM Despacho WHERE UPPER(codigo) = UPPER(:codigo) AND id != :id")
    suspend fun borrarMismoCodigo(codigo: String, id: Int)

    @Query("DELETE FROM DespachoDetalle WHERE despachoId = :despachoId")
    suspend fun borrarDetalles(despachoId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarDetalles(detalles: List<DespachoDetalle>)

    /**
     * Quita los despachos que el backend ya no tiene pendientes y que aquí no tienen una
     * recepción enviada (alguien más los recibió). sucursalId = null: de todas las sucursales.
     */
    @Query("""
        DELETE FROM Despacho
        WHERE id NOT IN (:vigentes) AND (:sucursalId IS NULL OR sucursalId = :sucursalId)
          AND NOT EXISTS (
            SELECT 1 FROM Recepcion r WHERE r.despachoId = Despacho.id AND r.estado IN ('ENVIADA', 'REVISADA')
          )
    """)
    suspend fun borrarRecibidosExcepto(vigentes: List<Int>, sucursalId: Int?)
}
