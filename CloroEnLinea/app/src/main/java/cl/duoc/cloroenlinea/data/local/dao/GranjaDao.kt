package cl.duoc.cloroenlinea.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Consulta base: cada punto con su ÚLTIMA medición (subconsulta ORDER BY fechaHora DESC LIMIT 1)
 * y la cantidad de alertas abiertas. Se reutiliza en dos consultas de abajo.
 */
private const val PUNTOS_RESUMEN = """
    SELECT p.*, g.nombre AS granjaNombre,
           m.valorPpm AS ultimoValor, m.fechaHora AS ultimaFecha, m.estado AS ultimoEstado,
           (SELECT COUNT(*) FROM alertas a WHERE a.puntoCodigo = p.codigo AND a.estado = 'ABIERTA') AS alertasAbiertas
    FROM puntos_medicion p
    INNER JOIN granjas g ON g.id = p.granjaId
    LEFT JOIN mediciones m ON m.id = (
        SELECT m2.id FROM mediciones m2 WHERE m2.puntoCodigo = p.codigo ORDER BY m2.fechaHora DESC LIMIT 1
    )
"""

/**
 * DAO = Data Access Object. Room genera la implementación en tiempo de compilación.
 * Las funciones que devuelven Flow se vuelven a emitir solas cuando cambia la tabla,
 * por eso la UI se actualiza sin recargar manualmente.
 */
@Dao
interface GranjaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarGranjas(granjas: List<GranjaEntity>)

    /** @Upsert: inserta si no existe o actualiza si ya existe (sin borrar la fila). */
    @Upsert
    suspend fun upsertPuntos(puntos: List<PuntoMedicionEntity>)

    @Query("DELETE FROM puntos_medicion WHERE codigo = :codigo")
    suspend fun eliminarPunto(codigo: String)

    /** Borra los puntos que ya no existen en el servidor. */
    @Query("DELETE FROM puntos_medicion WHERE codigo NOT IN (:codigos)")
    suspend fun eliminarPuntosExcepto(codigos: List<String>)

    @Query("SELECT COUNT(*) FROM granjas")
    suspend fun contarGranjas(): Int

    @Query("SELECT id FROM granjas")
    suspend fun obtenerIdsGranjas(): List<String>

    @Query("SELECT * FROM granjas ORDER BY id")
    suspend fun obtenerGranjas(): List<GranjaEntity>

    @Query("SELECT * FROM granjas WHERE id IN (:ids) ORDER BY nombre")
    fun observarGranjas(ids: List<String>): Flow<List<GranjaEntity>>

    @Query("SELECT nombre FROM granjas WHERE id = :id")
    suspend fun nombreGranja(id: String): String?

    @Query("SELECT * FROM puntos_medicion WHERE granjaId IN (:granjaIds) ORDER BY codigo")
    fun observarPuntosDeGranjas(granjaIds: List<String>): Flow<List<PuntoMedicionEntity>>

    @Query("SELECT codigo FROM puntos_medicion")
    suspend fun obtenerCodigosPuntos(): List<String>

    @Query("SELECT * FROM puntos_medicion WHERE codigo = :codigo")
    suspend fun obtenerPunto(codigo: String): PuntoMedicionEntity?

    @Query(PUNTOS_RESUMEN + " WHERE p.granjaId IN (:granjaIds) ORDER BY g.nombre, p.codigo")
    fun observarPuntosResumen(granjaIds: List<String>): Flow<List<PuntoResumen>>

    @Query(PUNTOS_RESUMEN + " WHERE p.codigo = :codigo")
    fun observarPuntoResumen(codigo: String): Flow<PuntoResumen?>
}
