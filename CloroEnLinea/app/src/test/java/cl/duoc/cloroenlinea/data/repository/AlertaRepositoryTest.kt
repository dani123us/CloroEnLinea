package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.dao.AlertaDao
import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.remote.AlertasApiService
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.dto.AccionDto
import cl.duoc.cloroenlinea.data.remote.dto.AlertaDto
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.nativo.NotificadorAlertas
import cl.duoc.cloroenlinea.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/**
 * Pruebas de alertas y acciones correctivas.
 * Se MOCKEA: la API de ms-alertas (Retrofit), los DAOs (Room) y el notificador (Android).
 */
class AlertaRepositoryTest {

    private val alertaDao = mockk<AlertaDao>(relaxed = true)
    private val granjaDao = mockk<GranjaDao>(relaxed = true)
    private val api = mockk<AlertasApiService>()
    private val notificador = mockk<NotificadorAlertas>(relaxed = true)
    private lateinit var repo: AlertaRepository

    private fun dto(id: Long, valor: Double, estado: EstadoAlerta = EstadoAlerta.ABIERTA) = AlertaDto(
        id, "G1-BB-02", "G1", null, if (valor < 3) TipoDesviacion.BAJO else TipoDesviacion.ALTO,
        if (valor < 2 || valor > 6) EstadoCloro.CRITICO else EstadoCloro.ADVERTENCIA, valor, estado, 1000, null, null, null, null
    )

    @Before
    fun preparar() {
        coEvery { granjaDao.nombreGranja(any()) } returns "Granja El Peumo"
        repo = AlertaRepository(alertaDao, granjaDao, api, notificador)
    }

    @Test
    fun primeraCargaNoNotificaYLuegoSiNotificaLasNuevas() = runTest {
        coEvery { api.alertas("G1") } returns listOf(dto(1, 1.5))
        coEvery { alertaDao.obtenerAlertas(listOf("G1")) } returns emptyList()
        assertEquals(ResultadoApi.Exito(0), repo.actualizarAlertas(listOf("G1")))
        coVerify { alertaDao.reemplazarAlertas(listOf("G1"), any()) }

        // segunda descarga: llega la alerta 2 (nueva) y la 1 ya existía
        coEvery { api.alertas("G1") } returns listOf(dto(1, 1.5), dto(2, 5.5))
        coEvery { alertaDao.obtenerAlertas(listOf("G1")) } returns listOf(Datos.alerta(1, 1.5))
        assertEquals(ResultadoApi.Exito(1), repo.actualizarAlertas(listOf("G1")))
        verify(exactly = 1) { notificador.notificar(match { it.id == 2L }, "Granja El Peumo") }
    }

    @Test
    fun alertaEscaladaACriticaTambienSeNotifica() = runTest {
        coEvery { api.alertas("G1") } returns emptyList()
        coEvery { alertaDao.obtenerAlertas(any()) } returns emptyList()
        repo.actualizarAlertas(listOf("G1")) // primera carga

        coEvery { api.alertas("G1") } returns listOf(dto(1, 6.5))
        coEvery { alertaDao.obtenerAlertas(any()) } returns listOf(Datos.alerta(1, 5.5))
        assertEquals(ResultadoApi.Exito(1), repo.actualizarAlertas(listOf("G1")))
    }

    @Test
    fun actualizarSinConexionOConError() = runTest {
        coEvery { api.alertas(any()) } throws IOException()
        assertEquals(ResultadoApi.SinConexion, repo.actualizarAlertas(listOf("G1")))
        coEvery { api.alertas(any()) } throws Datos.errorHttp(500, "falla")
        assertEquals(ResultadoApi.Error(500, "falla"), repo.actualizarAlertas(listOf("G1")))
    }

    @Test
    fun crudDeAcciones() = runTest {
        val creada = AccionDto(7, 1, "Purga", "Se purgó la línea", 1, "Camila Rojas", 2000)
        coEvery { api.acciones(1) } returns listOf(creada)
        coEvery { api.crearAccion(1, any()) } returns creada
        coEvery { api.actualizarAccion(7, any()) } returns creada.copy(descripcion = "Se ajustó la bomba")
        coEvery { api.eliminarAccion(7) } returns Response.success(204, Unit)

        assertEquals(ResultadoApi.Exito(Unit), repo.cargarAcciones(1))
        coVerify { alertaDao.reemplazarAcciones(1, match { it.size == 1 }) }

        assertEquals(ResultadoApi.Exito(Unit), repo.registrarAccion(1, "Purga", " Se purgó la línea ", null, Datos.operario))
        coVerify { api.crearAccion(1, match { it.descripcion == "Se purgó la línea" && it.usuarioId == 1L }) }

        assertEquals(ResultadoApi.Exito(Unit), repo.editarAccion(Datos.accion(), "Ajuste", "Se ajustó la bomba", null))
        assertEquals(ResultadoApi.Exito(Unit), repo.eliminarAccion(7))
        coVerify { alertaDao.eliminarAccion(7) }
    }

    @Test
    fun accionRechazadaPorElServidorNoSeGuarda() = runTest {
        coEvery { api.crearAccion(1, any()) } throws Datos.errorHttp(409, "La alerta está cerrada")
        assertEquals(ResultadoApi.Error(409, "La alerta está cerrada"), repo.registrarAccion(1, "Purga", "Se purgó la línea", null, Datos.operario))
        coVerify(exactly = 0) { alertaDao.upsertAcciones(any()) }

        coEvery { api.eliminarAccion(7) } throws IOException()
        assertSame(ResultadoApi.SinConexion, repo.eliminarAccion(7))
    }

    @Test
    fun cierreDeAlerta() = runTest {
        assertEquals(ResultadoCierre.SinPermiso, repo.cerrarAlerta(1, Datos.operario, "comentario"))

        coEvery { api.cerrarAlerta(1, any()) } returns dto(1, 1.5, EstadoAlerta.CERRADA)
        assertEquals(ResultadoCierre.Cerrada, repo.cerrarAlerta(1, Datos.supervisor, " Verificado "))
        coVerify { api.cerrarAlerta(1, match { it.rol == "SUPERVISOR" && it.comentario == "Verificado" }) }

        coEvery { api.cerrarAlerta(1, any()) } throws Datos.errorHttp(409, "Primero registra al menos una acción correctiva")
        assertEquals(ResultadoCierre.Rechazada("Primero registra al menos una acción correctiva"), repo.cerrarAlerta(1, Datos.supervisor, "ok ok"))

        coEvery { api.cerrarAlerta(1, any()) } throws IOException()
        assertEquals(ResultadoCierre.SinConexion, repo.cerrarAlerta(1, Datos.supervisor, "ok ok"))
    }

    @Test
    fun observadoresDelegarEnElDao() {
        every { alertaDao.observarAlertas(any()) } returns flowOf(emptyList())
        every { alertaDao.observarAlerta(1) } returns flowOf(null)
        every { alertaDao.observarAcciones(1) } returns flowOf(emptyList())
        every { alertaDao.observarCantidadAbiertas(any()) } returns flowOf(0)
        repo.observarAlertas(listOf("G1"))
        repo.observarAlerta(1)
        repo.observarAcciones(1)
        repo.observarCantidadAbiertas(listOf("G1"))
        verify { alertaDao.observarCantidadAbiertas(listOf("G1")) }
    }
}
