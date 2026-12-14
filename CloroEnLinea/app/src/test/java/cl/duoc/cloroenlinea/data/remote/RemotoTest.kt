package cl.duoc.cloroenlinea.data.remote

import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.remote.dto.AccionDto
import cl.duoc.cloroenlinea.data.remote.dto.AlertaDto
import cl.duoc.cloroenlinea.data.remote.dto.MedicionDto
import cl.duoc.cloroenlinea.data.remote.dto.PuntoDto
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.domain.model.TipoPunto
import cl.duoc.cloroenlinea.util.Datos
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/** Pruebas del manejo de respuestas HTTP y de la conversión DTO <-> entidad. */
class RemotoTest {

    @Test
    fun llamadaExitosa() = runTest {
        assertEquals(ResultadoApi.Exito(5), llamarApi { 5 })
    }

    @Test
    fun sinConexionCuandoHayIOException() = runTest {
        assertEquals(ResultadoApi.SinConexion, llamarApi<Int> { throw IOException("sin red") })
    }

    @Test
    fun errorHttpTraeElMensajeDelMicroservicio() = runTest {
        val r = llamarApi<Int> { throw Datos.errorHttp(409, "Primero registra una acción") }
        assertEquals(ResultadoApi.Error(409, "Primero registra una acción"), r)
        assertEquals("Primero registra una acción", r.mensajeParaUsuario())
    }

    @Test
    fun errorHttpSinJsonUsaMensajeGenerico() {
        val respuesta = Response.error<Any>(500, "falla".toResponseBody("text/plain".toMediaType()))
        assertEquals("Error del servidor (500)", mensajeDeError(respuesta))
        assertEquals("Error del servidor (desconocido)", mensajeDeError(null))
    }

    @Test
    fun deleteSinCuerpo() = runTest {
        assertEquals(ResultadoApi.Exito(Unit), llamarApiSinCuerpo { Response.success(204, Unit) })
        val noEncontrado = Response.error<Unit>(404, """{"mensaje":"No existe"}""".toResponseBody("application/json".toMediaType()))
        assertEquals(ResultadoApi.Error(404, "No existe"), llamarApiSinCuerpo { noEncontrado })
        assertEquals(ResultadoApi.SinConexion, llamarApiSinCuerpo { throw IOException() })
        assertEquals(ResultadoApi.Error(400, "x"), llamarApiSinCuerpo { throw Datos.errorHttp(400, "x") })
    }

    @Test
    fun mensajesParaElUsuario() {
        assertNull(ResultadoApi.Exito(1).mensajeParaUsuario())
        assertTrue(ResultadoApi.SinConexion.mensajeParaUsuario()!!.contains("microservicios"))
    }

    @Test
    fun conversionDeMedicion() {
        val dto = MedicionDto(id = 9, puntoCodigo = "G1-BB-02", valorPpm = 1.5, fechaHora = 10)
        val entidad = dto.aEntidad()
        assertEquals(9L, entidad.remoteId)
        assertEquals(EstadoCloro.CRITICO, entidad.estado)   // si el servidor no envía estado, se calcula
        assertEquals(OrigenMedicion.API, entidad.origen)
        assertTrue(entidad.sincronizada)

        val local = MedicionEntity(puntoCodigo = "G1-BB-02", valorPpm = 3.2, fechaHora = 5, estado = EstadoCloro.NORMAL,
            origen = OrigenMedicion.MANUAL, usuarioId = 1, observacion = "obs", latitud = 1.0, longitud = 2.0, sincronizada = false)
        val enviada = local.aDto()
        assertNull(enviada.id)
        assertEquals(OrigenMedicion.MANUAL, enviada.origen)
        assertEquals("obs", enviada.observacion)
    }

    @Test
    fun conversionDePuntoAlertaYAccion() {
        val punto = PuntoDto("G1-BB-04", "G1", "Galpón 4", TipoPunto.LINEA, "x", 1.0, 2.0)
        assertEquals(punto, punto.aEntidad().aDto())

        val alerta = AlertaDto(3, "G1-BB-02", "G1", null, TipoDesviacion.BAJO, EstadoCloro.CRITICO, 1.5,
            EstadoAlerta.ABIERTA, 100, null, null, null, null).aEntidad()
        assertEquals(3L, alerta.id)
        assertEquals("G1", alerta.granjaId)

        val accion = AccionDto(id = 4, tipoAccion = "Purga", descripcion = "Se purgó la línea", usuarioId = 1, usuarioNombre = "C")
        assertEquals(8L, accion.aEntidad(alertaIdPorDefecto = 8).alertaId)
    }

    @Test
    fun descripcionDelClima() {
        assertEquals("Despejado", descripcionClima(0))
        assertEquals("Parcialmente nublado", descripcionClima(2))
        assertEquals("Nublado", descripcionClima(3))
        assertEquals("Niebla", descripcionClima(45))
        assertEquals("Llovizna", descripcionClima(51))
        assertEquals("Lluvia", descripcionClima(63))
        assertEquals("Nieve", descripcionClima(71))
        assertEquals("Tormenta", descripcionClima(95))
        assertEquals("Sin información", descripcionClima(null))
    }
}
