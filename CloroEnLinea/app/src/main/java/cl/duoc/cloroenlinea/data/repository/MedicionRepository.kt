package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.local.dao.MedicionDao
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.data.remote.MonitoreoApiService
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.aDto
import cl.duoc.cloroenlinea.data.remote.aEntidad
import cl.duoc.cloroenlinea.data.remote.llamarApi
import cl.duoc.cloroenlinea.data.remote.llamarApiSinCuerpo
import cl.duoc.cloroenlinea.domain.Config
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion

sealed interface ResultadoSincronizacion {
    data class Exito(val recibidas: Int, val enviadas: Int, val alertasNuevas: Int) : ResultadoSincronizacion
    data object SinConexion : ResultadoSincronizacion
    data class Error(val mensaje: String) : ResultadoSincronizacion
}

data class ResultadoRegistro(val medicion: MedicionEntity, val enviada: Boolean)

/**
 * Repositorio de puntos y mediciones. Decide de dónde vienen los datos:
 *  - La UI SIEMPRE lee desde Room (caché local, funciona sin conexión).
 *  - sincronizar() conversa con ms-monitoreo y guarda lo recibido en Room;
 *    como la UI observa Room con Flow, se actualiza sola.
 */
class MedicionRepository(
    private val granjaDao: GranjaDao,
    private val medicionDao: MedicionDao,
    private val api: MonitoreoApiService,
    private val alertaRepository: AlertaRepository
) {
    fun observarPuntos(granjaIds: List<String>) = granjaDao.observarPuntosResumen(granjaIds)
    fun observarPunto(codigo: String) = granjaDao.observarPuntoResumen(codigo)
    fun observarGranjas(granjaIds: List<String>) = granjaDao.observarGranjas(granjaIds)
    fun observarPuntosDisponibles(granjaIds: List<String>) = granjaDao.observarPuntosDeGranjas(granjaIds)
    fun observarHistorial(codigo: String, desde: Long) = medicionDao.observarHistorial(codigo, desde)
    fun observarUltimaMedicion(codigo: String) = medicionDao.observarUltima(codigo)
    fun observarPendientes() = medicionDao.observarCantidadPendientes()
    fun observarEstadisticas(granjaIds: List<String>, desde: Long) = medicionDao.observarEstadisticasPorPunto(granjaIds, desde)

    suspend fun obtenerPunto(codigo: String) = granjaDao.obtenerPunto(codigo)

    /**
     * Sincronización completa con los microservicios:
     *  1) Envía las mediciones manuales pendientes        (POST /api/mediciones)
     *  2) Actualiza la lista de puntos                     (GET  /api/puntos)
     *  3) Pide lecturas nuevas al sistema de monitoreo     (POST /api/mediciones/lecturas)
     *  4) Descarga las mediciones nuevas                   (GET  /api/mediciones)
     *  5) Actualiza las alertas desde ms-alertas           (GET  /api/alertas)
     */
    suspend fun sincronizar(granjaIds: List<String>, solicitarLecturas: Boolean = true): ResultadoSincronizacion {
        val granjas = granjaIds.joinToString(",")

        // 1) Pendientes
        var enviadas = 0
        for (pendiente in medicionDao.obtenerPendientes()) {
            when (val r = llamarApi { api.registrarMedicion(pendiente.aDto()) }) {
                is ResultadoApi.Exito -> {
                    r.datos.id?.let { medicionDao.marcarSincronizada(pendiente.id, it) }
                    enviadas++
                }
                ResultadoApi.SinConexion -> return ResultadoSincronizacion.SinConexion
                is ResultadoApi.Error -> Unit // queda pendiente y se reintenta la próxima vez
            }
        }

        // 2) Puntos (solo de granjas que existen en el teléfono)
        val puntos = when (val r = llamarApi { api.puntos() }) {
            is ResultadoApi.Exito -> r.datos
            ResultadoApi.SinConexion -> return ResultadoSincronizacion.SinConexion
            is ResultadoApi.Error -> return ResultadoSincronizacion.Error(r.mensaje)
        }
        val granjasLocales = granjaDao.obtenerIdsGranjas().toSet()
        val puntosValidos = puntos.filter { it.granjaId in granjasLocales }.map { it.aEntidad() }
        granjaDao.upsertPuntos(puntosValidos)
        granjaDao.eliminarPuntosExcepto(puntosValidos.map { it.codigo })

        // 3) Lecturas nuevas del "sistema de monitoreo"
        var recibidas = 0
        if (solicitarLecturas) {
            when (val r = llamarApi { api.solicitarLecturas(granjas) }) {
                is ResultadoApi.Exito -> recibidas = r.datos.size
                ResultadoApi.SinConexion -> return ResultadoSincronizacion.SinConexion
                is ResultadoApi.Error -> return ResultadoSincronizacion.Error(r.mensaje)
            }
        }

        // 4) Mediciones nuevas (con 6 h de margen; las repetidas se ignoran por remoteId)
        val desde = medicionDao.ultimaFechaRemota()?.minus(6 * HORA)
            ?: (System.currentTimeMillis() - Config.DIAS_HISTORIAL * 24 * HORA)
        when (val r = llamarApi { api.mediciones(granjas, desde) }) {
            is ResultadoApi.Exito -> {
                val codigos = puntosValidos.map { it.codigo }.toSet()
                medicionDao.insertarRemotas(r.datos.filter { it.puntoCodigo in codigos }.map { it.aEntidad() })
            }
            ResultadoApi.SinConexion -> return ResultadoSincronizacion.SinConexion
            is ResultadoApi.Error -> return ResultadoSincronizacion.Error(r.mensaje)
        }

        // 5) Alertas
        val alertasNuevas = (alertaRepository.actualizarAlertas(granjaIds) as? ResultadoApi.Exito)?.datos ?: 0
        return ResultadoSincronizacion.Exito(recibidas, enviadas, alertasNuevas)
    }

    /**
     * Registro manual desde terreno:
     * 1) se guarda en Room como PENDIENTE (así nunca se pierde, aunque no haya señal);
     * 2) se intenta enviar de inmediato a ms-monitoreo;
     * 3) si se envió, ms-monitoreo avisa a ms-alertas y aquí se descargan las alertas.
     */
    suspend fun registrarMedicionManual(
        puntoCodigo: String,
        valorPpm: Double,
        observacion: String,
        latitud: Double?,
        longitud: Double?,
        usuarioId: Long,
        granjaIds: List<String>
    ): ResultadoRegistro {
        val local = MedicionEntity(
            puntoCodigo = puntoCodigo,
            valorPpm = valorPpm,
            fechaHora = System.currentTimeMillis(),
            estado = ReglasCloro.evaluar(valorPpm),
            origen = OrigenMedicion.MANUAL,
            usuarioId = usuarioId,
            observacion = observacion.trim().ifBlank { null },
            latitud = latitud,
            longitud = longitud,
            sincronizada = false
        )
        val guardada = local.copy(id = medicionDao.insertar(local))

        val respuesta = llamarApi { api.registrarMedicion(guardada.aDto()) }
        if (respuesta !is ResultadoApi.Exito || respuesta.datos.id == null) {
            return ResultadoRegistro(guardada, enviada = false)
        }
        medicionDao.marcarSincronizada(guardada.id, respuesta.datos.id)
        alertaRepository.actualizarAlertas(granjaIds)
        return ResultadoRegistro(guardada.copy(remoteId = respuesta.datos.id, sincronizada = true), enviada = true)
    }

    // ---------- CRUD de puntos de medición (ms-monitoreo) ----------

    /** POST /api/puntos */
    suspend fun crearPunto(punto: PuntoMedicionEntity): ResultadoApi<Unit> =
        llamarApi { api.crearPunto(punto.aDto()) }.alGuardar { granjaDao.upsertPuntos(listOf(it.aEntidad())) }

    /** PUT /api/puntos/{codigo} */
    suspend fun actualizarPunto(punto: PuntoMedicionEntity): ResultadoApi<Unit> =
        llamarApi { api.actualizarPunto(punto.codigo, punto.aDto()) }.alGuardar { granjaDao.upsertPuntos(listOf(it.aEntidad())) }

    /** DELETE /api/puntos/{codigo} */
    suspend fun eliminarPunto(codigo: String): ResultadoApi<Unit> =
        llamarApiSinCuerpo { api.eliminarPunto(codigo) }.alGuardar { granjaDao.eliminarPunto(codigo) }

    private companion object {
        const val HORA = 60 * 60 * 1000L
    }
}
