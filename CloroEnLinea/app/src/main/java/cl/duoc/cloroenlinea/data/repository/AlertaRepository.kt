package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.dao.AlertaDao
import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.remote.AlertasApiService
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.aEntidad
import cl.duoc.cloroenlinea.data.remote.dto.AccionDto
import cl.duoc.cloroenlinea.data.remote.dto.CierreRequest
import cl.duoc.cloroenlinea.data.remote.llamarApi
import cl.duoc.cloroenlinea.data.remote.llamarApiSinCuerpo
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.nativo.NotificadorAlertas

sealed interface ResultadoCierre {
    data object Cerrada : ResultadoCierre
    data object SinPermiso : ResultadoCierre
    data object SinConexion : ResultadoCierre
    /** El microservicio rechazó el cierre (ej: falta acción correctiva) con este mensaje. */
    data class Rechazada(val mensaje: String) : ResultadoCierre
}

/**
 * Alertas y acciones correctivas (sección 4 del caso).
 * La fuente de verdad es ms-alertas; Room guarda una copia para mostrarla sin conexión.
 * Las alertas las crea el SERVIDOR automáticamente cuando recibe una medición fuera de rango.
 */
class AlertaRepository(
    private val alertaDao: AlertaDao,
    private val granjaDao: GranjaDao,
    private val api: AlertasApiService,
    private val notificador: NotificadorAlertas
) {
    /** En la primera descarga de la sesión no se notifica (son alertas que ya existían). */
    private var primeraCarga = true

    fun observarAlertas(granjaIds: List<String>) = alertaDao.observarAlertas(granjaIds)
    fun observarAlerta(id: Long) = alertaDao.observarAlerta(id)
    fun observarAcciones(alertaId: Long) = alertaDao.observarAcciones(alertaId)
    fun observarCantidadAbiertas(granjaIds: List<String>) = alertaDao.observarCantidadAbiertas(granjaIds)

    /**
     * GET /api/alertas → actualiza la copia local.
     * Notifica las alertas NUEVAS y las que se ESCALARON a crítico. Devuelve cuántas notificó.
     */
    suspend fun actualizarAlertas(granjaIds: List<String>): ResultadoApi<Int> {
        val dtos = when (val r = llamarApi { api.alertas(granjaIds.joinToString(",")) }) {
            is ResultadoApi.Exito -> r.datos
            is ResultadoApi.Error -> return r
            ResultadoApi.SinConexion -> return ResultadoApi.SinConexion
        }

        val anteriores = alertaDao.obtenerAlertas(granjaIds).associateBy { it.id }
        val recibidas = dtos.map { it.aEntidad() }
        alertaDao.reemplazarAlertas(granjaIds, recibidas)

        val aNotificar = if (primeraCarga) emptyList() else recibidas.filter { alerta ->
            val anterior = anteriores[alerta.id]
            alerta.estado == EstadoAlerta.ABIERTA &&
                (anterior == null || (alerta.gravedad == EstadoCloro.CRITICO && anterior.gravedad != EstadoCloro.CRITICO))
        }
        primeraCarga = false
        aNotificar.forEach { notificador.notificar(it, granjaDao.nombreGranja(it.granjaId) ?: it.granjaId) }
        return ResultadoApi.Exito(aNotificar.size)
    }

    /** GET /api/alertas/{id}/acciones → reemplaza las acciones locales de esa alerta. */
    suspend fun cargarAcciones(alertaId: Long): ResultadoApi<Unit> =
        llamarApi { api.acciones(alertaId) }.alGuardar { acciones ->
            alertaDao.reemplazarAcciones(alertaId, acciones.map { it.aEntidad(alertaId) })
        }

    /** POST /api/alertas/{id}/acciones (Crear del CRUD). */
    suspend fun registrarAccion(
        alertaId: Long,
        tipoAccion: String,
        descripcion: String,
        fotoPath: String?,
        usuario: UsuarioSesion
    ): ResultadoApi<Unit> {
        val dto = AccionDto(
            tipoAccion = tipoAccion,
            descripcion = descripcion.trim(),
            usuarioId = usuario.id,
            usuarioNombre = usuario.nombre,
            fechaHora = System.currentTimeMillis(),
            fotoPath = fotoPath
        )
        return llamarApi { api.crearAccion(alertaId, dto) }.alGuardar {
            alertaDao.upsertAcciones(listOf(it.aEntidad(alertaId)))
        }
    }

    /** PUT /api/acciones/{id} (Actualizar del CRUD). */
    suspend fun editarAccion(
        accion: AccionCorrectivaEntity,
        tipoAccion: String,
        descripcion: String,
        fotoPath: String?
    ): ResultadoApi<Unit> {
        val dto = AccionDto(
            id = accion.id,
            alertaId = accion.alertaId,
            tipoAccion = tipoAccion,
            descripcion = descripcion.trim(),
            usuarioId = accion.usuarioId,
            usuarioNombre = accion.usuarioNombre,
            fechaHora = accion.fechaHora,
            fotoPath = fotoPath
        )
        return llamarApi { api.actualizarAccion(accion.id, dto) }.alGuardar {
            alertaDao.upsertAcciones(listOf(it.aEntidad(accion.alertaId)))
        }
    }

    /** DELETE /api/acciones/{id} (Eliminar del CRUD). */
    suspend fun eliminarAccion(accionId: Long): ResultadoApi<Unit> =
        llamarApiSinCuerpo { api.eliminarAccion(accionId) }.alGuardar {
            alertaDao.eliminarAccion(accionId)
        }

    /**
     * PUT /api/alertas/{id}/cerrar. Las reglas (acción registrada y última medición normal)
     * las valida ms-alertas; aquí solo se revisa el rol para no hacer una llamada inútil.
     */
    suspend fun cerrarAlerta(alertaId: Long, usuario: UsuarioSesion, comentario: String): ResultadoCierre {
        if (!usuario.puedeCerrarAlertas) return ResultadoCierre.SinPermiso
        val request = CierreRequest(usuario.id, usuario.nombre, usuario.rol.name, comentario.trim())
        return when (val r = llamarApi { api.cerrarAlerta(alertaId, request) }) {
            is ResultadoApi.Exito -> {
                alertaDao.upsertAlertas(listOf(r.datos.aEntidad()))
                ResultadoCierre.Cerrada
            }
            is ResultadoApi.Error -> ResultadoCierre.Rechazada(r.mensaje)
            ResultadoApi.SinConexion -> ResultadoCierre.SinConexion
        }
    }
}

/** Si la llamada fue exitosa, ejecuta "guardar" con los datos y devuelve Exito(Unit). */
internal suspend fun <T> ResultadoApi<T>.alGuardar(guardar: suspend (T) -> Unit): ResultadoApi<Unit> =
    when (this) {
        is ResultadoApi.Exito -> {
            guardar(datos)
            ResultadoApi.Exito(Unit)
        }
        is ResultadoApi.Error -> this
        ResultadoApi.SinConexion -> ResultadoApi.SinConexion
    }
