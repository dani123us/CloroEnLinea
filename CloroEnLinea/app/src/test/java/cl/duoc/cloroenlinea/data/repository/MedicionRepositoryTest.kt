package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.local.dao.MedicionDao
import cl.duoc.cloroenlinea.data.remote.MonitoreoApiService
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.dto.MedicionDto
import cl.duoc.cloroenlinea.data.remote.dto.PuntoDto
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion
import cl.duoc.cloroenlinea.domain.model.TipoPunto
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/**
 * Pruebas de sincronización, registro manual y CRUD de puntos.
 * Se MOCKEA ms-monitoreo (MonitoreoApiService), los DAOs y el AlertaRepository.
 */
class MedicionRepositoryTest {

    private val granjaDao = mockk<GranjaDao>(relaxed = true)
    private val medicionDao = mockk<MedicionDao>(relaxed = true)
    private val api = mockk<MonitoreoApiService>()
    private val alertaRepository = mockk<AlertaRepository>()
    private lateinit var repo: MedicionRepository

    private val puntoG1 = PuntoDto("G1-BB-02", "G1", "Galpón 2", TipoPunto.BEBEDERO, "x", 1.0, 2.0)
    private val puntoG9 = PuntoDto("G9-BB-01", "G9", "Galpón 1", TipoPunto.BEBEDERO, "x", 1.0, 2.0) // granja que no existe localmente

    @Before
    fun preparar() {
        coEvery { granjaDao.obtenerIdsGranjas() } returns listOf("G1", "G2", "G3")
        coEvery { medicionDao.obtenerPendientes() } returns emptyList()
        coEvery { medicionDao.ultimaFechaRemota() } returns null
        coEvery { api.puntos() } returns listOf(puntoG1, puntoG9)
        coEvery { api.solicitarLecturas(any()) } returns listOf(MedicionDto(100, "G1-BB-02", 4.0, 5000))
        coEvery { api.mediciones(any(), any()) } returns listOf(
            MedicionDto(100, "G1-BB-02", 4.0, 5000),
            MedicionDto(101, "G9-BB-01", 4.0, 5000) // se descarta: su punto no está en el teléfono
        )
        coEvery { alertaRepository.actualizarAlertas(any()) } returns ResultadoApi.Exito(2)
        repo = MedicionRepository(granjaDao, medicionDao, api, alertaRepository)
    }

    @Test
    fun sincronizacionCompleta() = runTest {
        val pendiente = Datos.medicion(1.5, id = 50, sincronizada = false).copy(origen = OrigenMedicion.MANUAL)
        coEvery { medicionDao.obtenerPendientes() } returns listOf(pendiente)
        coEvery { api.registrarMedicion(any()) } returns MedicionDto(900, "G1-BB-02", 1.5, 1000)

        val r = repo.sincronizar(listOf("G1"))

        assertEquals(ResultadoSincronizacion.Exito(recibidas = 1, enviadas = 1, alertasNuevas = 2), r)
        coVerify { medicionDao.marcarSincronizada(50, 900) }
        coVerify { granjaDao.upsertPuntos(match { it.map { p -> p.codigo } == listOf("G1-BB-02") }) }
        coVerify { granjaDao.eliminarPuntosExcepto(listOf("G1-BB-02")) }
        coVerify { medicionDao.insertarRemotas(match { it.size == 1 && it[0].remoteId == 100L }) }
        coVerify { api.solicitarLecturas("G1") }
    }

    @Test
    fun sinPedirLecturasYConHistorialPrevio() = runTest {
        coEvery { medicionDao.ultimaFechaRemota() } returns 10 * 3_600_000L
        val r = repo.sincronizar(listOf("G1", "G2"), solicitarLecturas = false)
        assertEquals(ResultadoSincronizacion.Exito(0, 0, 2), r)
        coVerify(exactly = 0) { api.solicitarLecturas(any()) }
        coVerify { api.mediciones("G1,G2", 4 * 3_600_000L) } // 6 horas de margen
    }

    @Test
    fun pendienteRechazadaQuedaParaDespues() = runTest {
        coEvery { medicionDao.obtenerPendientes() } returns listOf(Datos.medicion(1.5, id = 50, sincronizada = false))
        coEvery { api.registrarMedicion(any()) } throws Datos.errorHttp(404, "No existe el punto")
        val r = repo.sincronizar(listOf("G1"))
        assertEquals(0, (r as ResultadoSincronizacion.Exito).enviadas)
        coVerify(exactly = 0) { medicionDao.marcarSincronizada(any(), any()) }
    }

    @Test
    fun cadaPasoPuedeFallarSinConexion() = runTest {
        coEvery { medicionDao.obtenerPendientes() } returns listOf(Datos.medicion(1.5, sincronizada = false))
        coEvery { api.registrarMedicion(any()) } throws IOException()
        assertEquals(ResultadoSincronizacion.SinConexion, repo.sincronizar(listOf("G1")))

        coEvery { medicionDao.obtenerPendientes() } returns emptyList()
        coEvery { api.puntos() } throws IOException()
        assertEquals(ResultadoSincronizacion.SinConexion, repo.sincronizar(listOf("G1")))

        coEvery { api.puntos() } returns listOf(puntoG1)
        coEvery { api.solicitarLecturas(any()) } throws IOException()
        assertEquals(ResultadoSincronizacion.SinConexion, repo.sincronizar(listOf("G1")))

        coEvery { api.solicitarLecturas(any()) } returns emptyList()
        coEvery { api.mediciones(any(), any()) } throws IOException()
        assertEquals(ResultadoSincronizacion.SinConexion, repo.sincronizar(listOf("G1")))
    }

    @Test
    fun cadaPasoPuedeFallarConErrorDelServidor() = runTest {
        coEvery { api.puntos() } throws Datos.errorHttp(500, "Error en puntos")
        assertEquals(ResultadoSincronizacion.Error("Error en puntos"), repo.sincronizar(listOf("G1")))

        coEvery { api.puntos() } returns listOf(puntoG1)
        coEvery { api.solicitarLecturas(any()) } throws Datos.errorHttp(500, "Error en lecturas")
        assertEquals(ResultadoSincronizacion.Error("Error en lecturas"), repo.sincronizar(listOf("G1")))

        coEvery { api.solicitarLecturas(any()) } returns emptyList()
        coEvery { api.mediciones(any(), any()) } throws Datos.errorHttp(500, "Error en mediciones")
        assertEquals(ResultadoSincronizacion.Error("Error en mediciones"), repo.sincronizar(listOf("G1")))
    }

    @Test
    fun alertasSinConexionNoRompenLaSincronizacion() = runTest {
        coEvery { alertaRepository.actualizarAlertas(any()) } returns ResultadoApi.SinConexion
        assertEquals(ResultadoSincronizacion.Exito(1, 0, 0), repo.sincronizar(listOf("G1")))
    }

    @Test
    fun registroManualConConexionSeEnviaAlMicroservicio() = runTest {
        coEvery { medicionDao.insertar(any()) } returns 77
        coEvery { api.registrarMedicion(any()) } returns MedicionDto(901, "G1-BB-02", 1.5, 1000)

        val r = repo.registrarMedicionManual("G1-BB-02", 1.5, "  ", -33.0, -71.0, usuarioId = 1, granjaIds = listOf("G1"))

        assertTrue(r.enviada)
        assertEquals(EstadoCloro.CRITICO, r.medicion.estado)
        assertEquals(901L, r.medicion.remoteId)
        coVerify { medicionDao.insertar(match { !it.sincronizada && it.observacion == null && it.origen == OrigenMedicion.MANUAL }) }
        coVerify { medicionDao.marcarSincronizada(77, 901) }
        coVerify { alertaRepository.actualizarAlertas(listOf("G1")) }
    }

    @Test
    fun registroManualSinConexionQuedaPendiente() = runTest {
        coEvery { medicionDao.insertar(any()) } returns 78
        coEvery { api.registrarMedicion(any()) } throws IOException()

        val r = repo.registrarMedicionManual("G1-BB-02", 3.5, "ok", null, null, 1, listOf("G1"))

        assertFalse(r.enviada)
        assertFalse(r.medicion.sincronizada)
        coVerify(exactly = 0) { medicionDao.marcarSincronizada(any(), any()) }
    }

    @Test
    fun crudDePuntos() = runTest {
        val punto = Datos.punto("G1-BB-04")
        coEvery { api.crearPunto(any()) } returns puntoG1.copy(codigo = "G1-BB-04")
        coEvery { api.actualizarPunto("G1-BB-04", any()) } returns puntoG1.copy(codigo = "G1-BB-04", galpon = "Galpón 4B")
        coEvery { api.eliminarPunto("G1-BB-04") } returns Response.success(204, Unit)

        assertEquals(ResultadoApi.Exito(Unit), repo.crearPunto(punto))
        assertEquals(ResultadoApi.Exito(Unit), repo.actualizarPunto(punto))
        assertEquals(ResultadoApi.Exito(Unit), repo.eliminarPunto("G1-BB-04"))
        coVerify { granjaDao.eliminarPunto("G1-BB-04") }

        coEvery { api.crearPunto(any()) } throws Datos.errorHttp(409, "Ya existe un punto con el código G1-BB-04")
        assertEquals(ResultadoApi.Error(409, "Ya existe un punto con el código G1-BB-04"), repo.crearPunto(punto))
    }

    @Test
    fun observadoresDelegarEnLosDaos() = runTest {
        every { granjaDao.observarPuntosResumen(any()) } returns flowOf(emptyList())
        every { granjaDao.observarPuntoResumen(any()) } returns flowOf(null)
        every { granjaDao.observarGranjas(any()) } returns flowOf(emptyList())
        every { granjaDao.observarPuntosDeGranjas(any()) } returns flowOf(emptyList())
        every { medicionDao.observarHistorial(any(), any()) } returns flowOf(emptyList())
        every { medicionDao.observarUltima(any()) } returns flowOf(null)
        every { medicionDao.observarCantidadPendientes() } returns flowOf(0)
        every { medicionDao.observarEstadisticasPorPunto(any(), any()) } returns flowOf(emptyList())
        coEvery { granjaDao.obtenerPunto("G1-BB-02") } returns Datos.punto()

        repo.observarPuntos(listOf("G1")); repo.observarPunto("G1-BB-02"); repo.observarGranjas(listOf("G1"))
        repo.observarPuntosDisponibles(listOf("G1")); repo.observarHistorial("G1-BB-02", 0); repo.observarUltimaMedicion("G1-BB-02")
        repo.observarPendientes(); repo.observarEstadisticas(listOf("G1"), 0)
        assertEquals("G1-BB-02", repo.obtenerPunto("G1-BB-02")?.codigo)
        verify { medicionDao.observarEstadisticasPorPunto(listOf("G1"), 0) }
    }
}
