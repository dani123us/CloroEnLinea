package cl.duoc.cloroenlinea.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.Clima
import cl.duoc.cloroenlinea.data.repository.ClimaRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoSincronizacion
import cl.duoc.cloroenlinea.domain.Config
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import cl.duoc.cloroenlinea.ui.screens.detalle.DetallePuntoViewModel
import cl.duoc.cloroenlinea.ui.screens.detalle.EstadoClima
import cl.duoc.cloroenlinea.ui.screens.detalle.Periodo
import cl.duoc.cloroenlinea.ui.screens.puntos.PuntosViewModel
import cl.duoc.cloroenlinea.util.Datos
import cl.duoc.cloroenlinea.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PuntosYDetalleViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()
    private val repo = mockk<MedicionRepository>()
    private val sesion = MutableStateFlow<UsuarioSesion?>(Datos.supervisor)

    @Before
    fun preparar() {
        every { auth.sesion } returns sesion
        every { repo.observarPuntos(any()) } returns flowOf(
            listOf(Datos.puntoResumen("G1-BB-02", "G1", 1.5, alertas = 1), Datos.puntoResumen("G2-LD-01", "G2", 4.0))
        )
        every { repo.observarGranjas(any()) } returns flowOf(emptyList())
        every { repo.observarPendientes() } returns flowOf(2)
        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.Exito(0, 0, 0)
    }

    /**
     * PuntosViewModel tiene un ciclo infinito (sincroniza cada 5 min). Se crea dentro de un
     * ViewModelStore y al final se llama store.clear(): igual que cuando Android cierra la pantalla,
     * eso cancela viewModelScope y la prueba puede terminar.
     */
    private fun TestScope.conPuntosViewModel(prueba: TestScope.(PuntosViewModel) -> Unit) {
        val store = ViewModelStore()
        val vm = ViewModelProvider(store, object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PuntosViewModel(auth, repo) as T
        })[PuntosViewModel::class.java]
        try {
            prueba(vm)
        } finally {
            store.clear()
        }
    }

    @Test
    fun puntosCombinaDatosYFiltroPorGranja() = runTest {
        conPuntosViewModel { vm ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        val s = vm.uiState.value
        assertEquals(2, s.puntosFiltrados.size)
        assertEquals(1, s.cantidad(EstadoCloro.CRITICO))
        assertEquals(2, s.pendientes)
        assertTrue(s.puedeAdministrar)

        vm.seleccionarGranja("G2")
        assertEquals(listOf("G2-LD-01"), vm.uiState.value.puntosFiltrados.map { it.punto.codigo })
        assertEquals(0, vm.uiState.value.cantidad(EstadoCloro.CRITICO))
        }
    }

    @Test
    fun alAbrirDescargaSinPedirLecturasYLuegoCadaCincoMinutos() = runTest {
        conPuntosViewModel {
            coVerify(exactly = 1) { repo.sincronizar(listOf("G1", "G2"), false) }
            // Se adelanta el reloj del dispatcher principal (donde corre viewModelScope)
            reglaMain.dispatcher.scheduler.advanceTimeBy(Config.INTERVALO_SINCRONIZACION_MS + 1)
            coVerify(exactly = 1) { repo.sincronizar(listOf("G1", "G2"), true) }
        }
    }

    @Test
    fun mensajesDeSincronizacion() = runTest {
        conPuntosViewModel { vm ->
        val mensajes = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.mensajes.collect { mensajes += it } }

        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.Exito(12, 0, 0)
        vm.sincronizar()
        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.Exito(12, 2, 0)
        vm.sincronizar()
        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.Exito(12, 0, 3)
        vm.sincronizar()
        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.SinConexion
        vm.sincronizar()
        vm.sincronizar(automatico = true) // automático sin conexión: no molesta al usuario
        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.Error("falla")
        vm.sincronizar()
        vm.sincronizar(automatico = true)
        coEvery { repo.sincronizar(any(), any()) } returns ResultadoSincronizacion.Exito(12, 0, 0)
        vm.sincronizar(automatico = true) // automático sin novedades: no muestra nada

        assertEquals(
            listOf(
                "Datos actualizados (12 lecturas nuevas)",
                "Datos actualizados · 2 medición(es) pendiente(s) enviada(s)",
                "3 alerta(s) nueva(s) detectada(s)",
                "Sin conexión con los microservicios: se muestran los últimos datos guardados",
                "Error al sincronizar: falla"
            ),
            mensajes
        )
        }
    }

    @Test
    fun sinSesionNoSincroniza() = runTest {
        sesion.value = null
        conPuntosViewModel { vm ->
            vm.sincronizar()
            coVerify(exactly = 0) { repo.sincronizar(any(), any()) }
        }
    }

    // ---------- Detalle de punto + API externa ----------

    private fun detalle(clima: ClimaRepository): DetallePuntoViewModel {
        every { repo.observarPunto("G1-BB-02") } returns flowOf(Datos.puntoResumen())
        every { repo.observarHistorial("G1-BB-02", any()) } returns flowOf(
            listOf(Datos.medicion(3.0, 1, id = 1), Datos.medicion(5.0, 2, id = 2), Datos.medicion(4.0, 3, id = 3))
        )
        coEvery { repo.obtenerPunto("G1-BB-02") } returns Datos.punto()
        return DetallePuntoViewModel(SavedStateHandle(mapOf(Rutas.ARG_PUNTO to "G1-BB-02")), repo, auth, clima)
    }

    @Test
    fun detalleCalculaEstadisticasYMuestraElClima() = runTest(reglaMain.dispatcher) {
        val clima = mockk<ClimaRepository>()
        coEvery { clima.obtenerClima(any(), any()) } returns ResultadoApi.Exito(Clima(22.0, 40, 10.0, "Despejado", "12:00"))
        val vm = detalle(clima)
        backgroundScope.launch { vm.uiState.collect {} }

        val s = vm.uiState.value
        assertEquals("G1-BB-02", vm.puntoCodigo)
        assertEquals(4.0, s.estadisticas!!.promedio, 0.001)
        assertEquals(3.0, s.estadisticas!!.minimo, 0.001)
        assertEquals(listOf(3L, 2L, 1L), s.ultimas.map { it.id }) // la más nueva primero
        assertTrue(s.puedeRegistrar)
        assertEquals("Despejado", (s.clima as EstadoClima.Disponible).clima.descripcion)

        vm.cambiarPeriodo(Periodo.DIAS_30)
        assertEquals(Periodo.DIAS_30, vm.uiState.value.periodo)
    }

    @Test
    fun climaNoDisponible() = runTest(reglaMain.dispatcher) {
        val clima = mockk<ClimaRepository>()
        coEvery { clima.obtenerClima(any(), any()) } returns ResultadoApi.SinConexion
        val vm = detalle(clima)
        backgroundScope.launch { vm.uiState.collect {} }
        assertEquals(EstadoClima.NoDisponible("Sin conexión a internet"), vm.uiState.value.clima)

        coEvery { clima.obtenerClima(any(), any()) } returns ResultadoApi.Error(400, "Latitud inválida")
        vm.cargarClima()
        assertEquals(EstadoClima.NoDisponible("Latitud inválida"), vm.uiState.value.clima)

        coEvery { repo.obtenerPunto("G1-BB-02") } returns null
        vm.cargarClima()
        assertEquals(EstadoClima.NoDisponible("Punto no encontrado"), vm.uiState.value.clima)
    }

    @Test
    fun detalleSinMedicionesNoTieneEstadisticas() = runTest(reglaMain.dispatcher) {
        val clima = mockk<ClimaRepository>(relaxed = true)
        val vm = detalle(clima)
        every { repo.observarHistorial("G1-BB-02", any()) } returns flowOf(emptyList())
        vm.cambiarPeriodo(Periodo.DIAS_7)
        backgroundScope.launch { vm.uiState.collect {} }
        assertNull(vm.uiState.value.estadisticas)
        sesion.value = Datos.jefatura
        assertFalse(vm.uiState.value.puedeRegistrar)
    }
}
