package cl.duoc.cloroenlinea.util

import cl.duoc.cloroenlinea.data.local.consulta.AlertaConPunto
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.local.entity.AlertaEntity
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.TipoPunto
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.HttpException
import retrofit2.Response

/**
 * Regla de JUnit: reemplaza Dispatchers.Main (que en una prueba JVM no existe)
 * por un dispatcher de prueba. Así viewModelScope funciona en las pruebas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Datos de prueba reutilizables. */
object Datos {
    val operario = UsuarioSesion(1, "Camila Rojas", "operario@cloro.cl", Rol.OPERARIO, listOf("G1"))
    val supervisor = UsuarioSesion(10, "Rodrigo Silva", "supervisor@cloro.cl", Rol.SUPERVISOR, listOf("G1", "G2"))
    val jefatura = UsuarioSesion(14, "Patricio Reyes", "jefatura@cloro.cl", Rol.JEFATURA, listOf("G1", "G2", "G3"))
    val administrador = UsuarioSesion(16, "Sofía Ramírez", "admin@cloro.cl", Rol.ADMINISTRADOR, listOf("G1", "G2", "G3"))

    fun usuarioDto(id: Long = 1, rol: Rol = Rol.OPERARIO, activo: Boolean = true, granjas: List<String> = listOf("G1")) =
        cl.duoc.cloroenlinea.data.remote.dto.UsuarioDto(id, "Usuario $id", "u$id@cloro.cl", rol, activo, granjas)

    fun punto(codigo: String = "G1-BB-02", granja: String = "G1") =
        PuntoMedicionEntity(codigo, granja, "Galpón 2", TipoPunto.BEBEDERO, "Extremo", -33.68, -71.21)

    fun medicion(valor: Double, fecha: Long = 1_000L, punto: String = "G1-BB-02", id: Long = 1, sincronizada: Boolean = true) =
        MedicionEntity(
            id = id, remoteId = if (sincronizada) id else null, puntoCodigo = punto, valorPpm = valor, fechaHora = fecha,
            estado = ReglasCloro.evaluar(valor), origen = OrigenMedicion.API, sincronizada = sincronizada
        )

    fun puntoResumen(codigo: String = "G1-BB-02", granja: String = "G1", valor: Double? = 4.0, alertas: Int = 0) =
        PuntoResumen(
            punto = punto(codigo, granja), granjaNombre = "Granja $granja", ultimoValor = valor,
            ultimaFecha = valor?.let { 1_000L }, ultimoEstado = valor?.let { ReglasCloro.evaluar(it) }, alertasAbiertas = alertas
        )

    fun alerta(id: Long = 1, valor: Double = 1.5, estado: EstadoAlerta = EstadoAlerta.ABIERTA, fecha: Long = 1_000L, granja: String = "G1") =
        AlertaEntity(
            id = id, puntoCodigo = "G1-BB-02", granjaId = granja, tipo = ReglasCloro.tipoDesviacion(valor)!!,
            gravedad = ReglasCloro.evaluar(valor), valorPpm = valor, estado = estado, fechaCreacion = fecha
        )

    fun alertaConPunto(alerta: AlertaEntity = alerta()) = AlertaConPunto(alerta, "Galpón 2", "Granja El Peumo")

    fun accion(id: Long = 7, alertaId: Long = 1, usuarioId: Long = 1, foto: String? = null) =
        AccionCorrectivaEntity(id, alertaId, "Purga o lavado de línea", "Se purgó la línea completa", usuarioId, "Camila Rojas", 2_000L, foto)

    /** Simula una respuesta de error de un microservicio: {"mensaje": "..."} con el código HTTP. */
    fun errorHttp(codigo: Int, mensaje: String) = HttpException(
        Response.error<Any>(codigo, """{"mensaje":"$mensaje"}""".toResponseBody("application/json".toMediaType()))
    )
}
