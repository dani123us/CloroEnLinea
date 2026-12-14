package cl.duoc.cloroenlinea.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoRegistro
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.nativo.ResultadoUbicacion
import cl.duoc.cloroenlinea.nativo.UbicacionHelper
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import cl.duoc.cloroenlinea.ui.screens.medicion.RegistrarMedicionViewModel
import cl.duoc.cloroenlinea.util.Datos
import cl.duoc.cloroenlinea.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Formulario de registro de medición: validaciones, vista previa, GPS (mockeado) y guardado. */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistrarMedicionViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()
    private val repo = mockk<MedicionRepository>()
    private val gps = mockk<UbicacionHelper>()
    private val punto = Datos.punto()

    @Before
    fun preparar() {
        every { auth.sesion } returns MutableStateFlow<UsuarioSesion?>(Datos.operario)
        every { repo.observarPuntosDisponibles(listOf("G1")) } returns flowOf(listOf(punto))
        every { gps.distanciaMetros(any(), any(), any(), any()) } returns 25f
    }

    private fun crear(puntoInicial: String? = null) =
        RegistrarMedicionViewModel(SavedStateHandle(mapOf(Rutas.ARG_PUNTO to puntoInicial)), repo, auth, gps)

    @Test
    fun guardarVacioMuestraErroresSinLlamarAlRepositorio() {
        val vm = crear()
        vm.guardar()
        val s = vm.uiState.value
        assertEquals("Selecciona un punto de medición", s.puntoError)
        assertEquals("Ingresa el nivel de cloro libre", s.valorError)
        assertEquals(1, s.intentosFallidos)
        coVerify(exactly = 0) { repo.registrarMedicionManual(any(), any(), any(), any(), any(), any(), any()) }

        vm.onValorChange("12") // con validación en vivo
        assertEquals("Fuera del rango del instrumento (0 a 10 ppm)", vm.uiState.value.valorError)
        vm.onObservacionChange("x".repeat(201))
        assertNotNull(vm.uiState.value.observacionError)
    }

    @Test
    fun vistaPreviaDelEstado() {
        val vm = crear("G1-BB-02")
        assertEquals(punto, vm.uiState.value.puntoSeleccionado)
        vm.onValorChange("1.5")
        assertEquals("1,5", vm.uiState.value.valorTexto)
        assertEquals(EstadoCloro.CRITICO, vm.uiState.value.estadoPrevisto)
        assertEquals(TipoDesviacion.BAJO, vm.uiState.value.tipoPrevisto)
        vm.onValorChange("abc")
        assertNull(vm.uiState.value.estadoPrevisto)
    }

    @Test
    fun guardarEnviaAlRepositorioYMuestraConfirmacion() {
        coEvery { repo.registrarMedicionManual(any(), any(), any(), any(), any(), any(), any()) } answers {
            ResultadoRegistro(Datos.medicion(secondArg()), enviada = true)
        }
        val vm = crear()
        vm.onPuntoSeleccionado(punto)
        vm.onValorChange("1,5")
        vm.onObservacionChange("agua turbia")
        vm.guardar()

        val guardada = vm.uiState.value.guardada!!
        assertTrue(guardada.enviada)
        assertTrue(guardada.generaAlerta)
        assertEquals(EstadoCloro.CRITICO, guardada.estado)
        coVerify { repo.registrarMedicionManual("G1-BB-02", 1.5, "agua turbia", null, null, 1, listOf("G1")) }

        vm.nuevaMedicion()
        assertNull(vm.uiState.value.guardada)
        assertEquals("", vm.uiState.value.valorTexto)
    }

    @Test
    fun ubicacionGpsExitosa() {
        coEvery { gps.obtenerUbicacionActual() } returns ResultadoUbicacion.Exito(-33.68, -71.21, 8f)
        val vm = crear("G1-BB-02")
        vm.obtenerUbicacion()
        val s = vm.uiState.value
        assertTrue(s.tieneUbicacion)
        assertEquals(25f, s.distanciaAlPuntoMetros)
        assertFalse(s.buscandoUbicacion)

        vm.onPuntoSeleccionado(punto) // recalcula la distancia
        vm.quitarUbicacion()
        assertFalse(vm.uiState.value.tieneUbicacion)
    }

    @Test
    fun ubicacionGpsConProblemas() {
        val vm = crear()
        coEvery { gps.obtenerUbicacionActual() } returns ResultadoUbicacion.GpsDesactivado
        vm.obtenerUbicacion()
        assertTrue(vm.uiState.value.mensajeUbicacion!!.contains("desactivado"))

        coEvery { gps.obtenerUbicacionActual() } returns ResultadoUbicacion.NoDisponible
        vm.obtenerUbicacion()
        assertTrue(vm.uiState.value.mensajeUbicacion!!.contains("No se pudo"))

        coEvery { gps.obtenerUbicacionActual() } returns ResultadoUbicacion.SinPermiso
        vm.obtenerUbicacion()
        assertTrue(vm.uiState.value.mensajeUbicacion!!.contains("Sin permiso"))
        assertFalse(vm.uiState.value.tieneUbicacion)
    }
}
