package cl.duoc.cloroenlinea.data.local.consulta

import androidx.room.Embedded
import cl.duoc.cloroenlinea.data.local.entity.AlertaEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.domain.model.EstadoCloro

/**
 * Clases que reciben el resultado de consultas con JOIN.
 * No son tablas: Room llena sus campos con las columnas que devuelve el SELECT.
 */

/** Un punto de medición + su última medición + cantidad de alertas abiertas. */
data class PuntoResumen(
    @Embedded val punto: PuntoMedicionEntity,
    val granjaNombre: String,
    val ultimoValor: Double?,
    val ultimaFecha: Long?,
    val ultimoEstado: EstadoCloro?,
    val alertasAbiertas: Int
)

/** Una alerta + datos del punto y la granja para mostrarla sin otra consulta. */
data class AlertaConPunto(
    @Embedded val alerta: AlertaEntity,
    val galpon: String,
    val granjaNombre: String
)

/** Promedio, mínimo y máximo de cloro por punto en un período (panel de jefatura). */
data class EstadisticaPunto(
    val puntoCodigo: String,
    val granjaNombre: String,
    val promedio: Double,
    val minimo: Double,
    val maximo: Double,
    val total: Int
)
