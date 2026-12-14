package cl.duoc.cloroenlinea.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.duoc.cloroenlinea.data.local.consulta.EstadisticaPunto
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicionDao {

    /** Devuelve el id local generado por la base de datos. */
    @Insert
    suspend fun insertar(medicion: MedicionEntity): Long

    /**
     * Mediciones descargadas de ms-monitoreo. IGNORE: si el remoteId ya existe
     * (por ejemplo, una medición manual que ya se había enviado) no se duplica.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarRemotas(mediciones: List<MedicionEntity>)

    /** Fecha de la medición más reciente que vino del servidor (para descargar solo lo nuevo). */
    @Query("SELECT MAX(fechaHora) FROM mediciones WHERE remoteId IS NOT NULL")
    suspend fun ultimaFechaRemota(): Long?

    /** Historial de un punto desde una fecha (24 h, 7 días o 30 días — respuesta 27). */
    @Query("SELECT * FROM mediciones WHERE puntoCodigo = :puntoCodigo AND fechaHora >= :desde ORDER BY fechaHora ASC")
    fun observarHistorial(puntoCodigo: String, desde: Long): Flow<List<MedicionEntity>>

    @Query("SELECT * FROM mediciones WHERE puntoCodigo = :puntoCodigo ORDER BY fechaHora DESC LIMIT 1")
    fun observarUltima(puntoCodigo: String): Flow<MedicionEntity?>

    // ----- Sincronización (modo sin conexión) -----

    @Query("SELECT * FROM mediciones WHERE sincronizada = 0 ORDER BY fechaHora")
    suspend fun obtenerPendientes(): List<MedicionEntity>

    @Query("SELECT COUNT(*) FROM mediciones WHERE sincronizada = 0")
    fun observarCantidadPendientes(): Flow<Int>

    /** Después de enviarla a ms-monitoreo se guarda el id que asignó el servidor. */
    @Query("UPDATE mediciones SET sincronizada = 1, remoteId = :remoteId WHERE id = :id")
    suspend fun marcarSincronizada(id: Long, remoteId: Long)

    // ----- Panel de jefatura (respuesta 28) -----

    @Query(
        """SELECT p.codigo AS puntoCodigo, g.nombre AS granjaNombre,
                  AVG(m.valorPpm) AS promedio, MIN(m.valorPpm) AS minimo, MAX(m.valorPpm) AS maximo,
                  COUNT(m.id) AS total
           FROM mediciones m
           INNER JOIN puntos_medicion p ON p.codigo = m.puntoCodigo
           INNER JOIN granjas g ON g.id = p.granjaId
           WHERE p.granjaId IN (:granjaIds) AND m.fechaHora >= :desde
           GROUP BY p.codigo
           ORDER BY g.nombre, p.codigo"""
    )
    fun observarEstadisticasPorPunto(granjaIds: List<String>, desde: Long): Flow<List<EstadisticaPunto>>
}
