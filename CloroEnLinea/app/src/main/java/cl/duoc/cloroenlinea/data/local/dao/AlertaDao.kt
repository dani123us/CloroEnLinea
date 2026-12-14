package cl.duoc.cloroenlinea.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import cl.duoc.cloroenlinea.data.local.consulta.AlertaConPunto
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.local.entity.AlertaEntity
import kotlinx.coroutines.flow.Flow

/** LEFT JOIN: si el punto fue eliminado, la alerta igual se muestra (con "Punto eliminado"). */
private const val ALERTA_CON_PUNTO = """
    SELECT a.*, COALESCE(p.galpon, 'Punto eliminado') AS galpon, COALESCE(g.nombre, a.granjaId) AS granjaNombre
    FROM alertas a
    LEFT JOIN puntos_medicion p ON p.codigo = a.puntoCodigo
    LEFT JOIN granjas g ON g.id = a.granjaId
"""

/** Caché local de las alertas y acciones correctivas de ms-alertas. */
@Dao
abstract class AlertaDao {

    /** Inserta o actualiza sin borrar la fila (así no se pierden sus acciones por CASCADE). */
    @Upsert
    abstract suspend fun upsertAlertas(alertas: List<AlertaEntity>)

    @Query("DELETE FROM alertas WHERE granjaId IN (:granjaIds) AND id NOT IN (:ids)")
    abstract suspend fun eliminarAlertasExcepto(granjaIds: List<String>, ids: List<Long>)

    @Query("SELECT * FROM alertas WHERE granjaId IN (:granjaIds)")
    abstract suspend fun obtenerAlertas(granjaIds: List<String>): List<AlertaEntity>

    /** Reemplaza las alertas de esas granjas por las que llegaron del servidor, en una sola transacción. */
    @Transaction
    open suspend fun reemplazarAlertas(granjaIds: List<String>, alertas: List<AlertaEntity>) {
        eliminarAlertasExcepto(granjaIds, alertas.map { it.id })
        upsertAlertas(alertas)
    }

    /** Críticas primero y luego las más recientes. */
    @Query(
        ALERTA_CON_PUNTO + """ WHERE a.granjaId IN (:granjaIds)
        ORDER BY CASE a.gravedad WHEN 'CRITICO' THEN 0 ELSE 1 END, a.fechaCreacion DESC"""
    )
    abstract fun observarAlertas(granjaIds: List<String>): Flow<List<AlertaConPunto>>

    @Query(ALERTA_CON_PUNTO + " WHERE a.id = :id")
    abstract fun observarAlerta(id: Long): Flow<AlertaConPunto?>

    @Query("SELECT COUNT(*) FROM alertas WHERE estado = 'ABIERTA' AND granjaId IN (:granjaIds)")
    abstract fun observarCantidadAbiertas(granjaIds: List<String>): Flow<Int>

    // ----- Acciones correctivas -----

    @Upsert
    abstract suspend fun upsertAcciones(acciones: List<AccionCorrectivaEntity>)

    @Query("DELETE FROM acciones_correctivas WHERE alertaId = :alertaId")
    abstract suspend fun eliminarAccionesDeAlerta(alertaId: Long)

    @Query("DELETE FROM acciones_correctivas WHERE id = :id")
    abstract suspend fun eliminarAccion(id: Long)

    @Transaction
    open suspend fun reemplazarAcciones(alertaId: Long, acciones: List<AccionCorrectivaEntity>) {
        eliminarAccionesDeAlerta(alertaId)
        upsertAcciones(acciones)
    }

    @Query("SELECT * FROM acciones_correctivas WHERE alertaId = :alertaId ORDER BY fechaHora DESC")
    abstract fun observarAcciones(alertaId: Long): Flow<List<AccionCorrectivaEntity>>
}
