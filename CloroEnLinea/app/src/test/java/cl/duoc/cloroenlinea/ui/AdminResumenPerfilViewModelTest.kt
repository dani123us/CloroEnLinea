package cl.duoc.cloroenlinea.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.cloroenlinea.data.local.consulta.EstadisticaPunto
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoSincronizacion
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.TipoPunto
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import cl.duoc.cloroenlinea.ui.screens.admin.AdminPuntosViewModel
import cl.duoc.cloroenlinea.ui.screens.admin.FormularioPuntoViewModel
import cl.duoc.cloroenlinea.ui.screens.detalle.Periodo
import cl.duoc.cloroenlinea.ui.screens.perfil.PerfilViewModel
import cl.duoc.cloroenlinea.ui.screens.resumen.ResumenViewModel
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
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminResumenPerfilViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>(relaxed = true)
    private val repo = mockk<MedicionRepository>()
    private val sesion = MutableStateFlow<UsuarioSesion?>(Datos.supervisor)
    private val granjas = listOf(GranjaEntity("G1", "Granja El Peumo", "Melipilla"), GranjaEntity("G2", "Granja Los Aromos", "San Pedro"))

    @Before
    fun preparar() {
        every { auth.sesion } returns sesion
        every { repo.observarPuntos(any()) } returns flowOf(
            listOf(Datos.puntoResumen("G1-BB-02", "G1", 1.5), Datos.puntoResumen("G1-LD-01", "G1", 4.0), Datos.puntoResumen("G2-LD-01", "G2", 5.5))
        )
        every { repo.observarGranjas(any()) } returns flowOf(granjas)
        every { repo.observarPendientes() } returns flowOf(1)
    }

    // ---------- CRUD de puntos: lista y eliminar ----------

    @Test
    fun eliminarPuntoConConfirmacion() = runTest(reglaMain.dispatcher) {
        coEvery { repo.eliminarPunto("G1-BB-02") } returns ResultadoApi.Exito(Unit)
        val vm = AdminPuntosViewModel(auth, repo)
        backgroundScope.launch { vm.uiState.collect {} }
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        assertEquals(3, vm.uiState.value.puntos.size)
        val punto = vm.uiState.value.puntos.first()
        vm.pedirEliminar(punto)
        assertEquals(punto, vm.uiState.value.puntoAEliminar)
        vm.confirmarEliminar()

        coVerify { repo.eliminarPunto("G1-BB-02") }
        assertNull(vm.uiState.value.puntoAEliminar)
        assertEquals("Punto G1-BB-02 eliminado", mensajes.last())

        coEvery { repo.eliminarPunto(any()) } returns ResultadoApi.SinConexion
        vm.pedirEliminar(punto)
        vm.confirmarEliminar()
        assertTrue(mensajes.last().contains("No hay conexión"))

        vm.pedirEliminar(punto)
        vm.cancelarEliminar()
        vm.confirmarEliminar()
        coVerify(exactly = 2) { repo.eliminarPunto(any()) }
    }

    @Test
    fun refrescarListaDesdeElServidor() = runTest(reglaMain.dispatcher) {
        val vm = AdminPuntosViewModel(auth, repo)
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        coEvery { repo.sincronizar(any(), false) } returns ResultadoSincronizacion.Exito(0, 0, 0)
        vm.refrescar()
        coEvery { repo.sincronizar(any(), false) } returns ResultadoSincronizacion.SinConexion
        vm.refrescar()
        coEvery { repo.sincronizar(any(), false) } returns ResultadoSincronizacion.Error("falla")
        vm.refrescar()

        assertEquals(listOf("Sin conexión con ms-monitoreo", "falla"), mensajes)
    }

    // ---------- CRUD de puntos: crear y editar ----------

    private fun formulario(codigo: String? = null) =
        FormularioPuntoViewModel(SavedStateHandle(mapOf(Rutas.ARG_CODIGO_EDITAR to codigo)), auth, repo)

    @Test
    fun crearPuntoValidaTodosLosCampos() {
        coEvery { repo.crearPunto(any()) } returns ResultadoApi.Exito(Unit)
        val vm = formulario()
        assertFalse(vm.uiState.value.esEdicion)
        assertEquals(2, vm.uiState.value.granjas.size)

        vm.guardar()
        val e = vm.uiState.value
        listOf(e.codigoError, e.granjaError, e.galponError, e.tipoError, e.ubicacionError, e.latitudError, e.longitudError)
            .forEach { assertNotNull(it) }
        assertEquals(1, e.intentosFallidos)

        vm.onGranja(granjas[1])
        vm.onCodigo("g1-bb-04")       // se pasa a mayúsculas
        vm.onGalpon("Galpón 4")
        vm.onTipo(TipoPunto.BEBEDERO)
        vm.onUbicacion("Extremo de la línea")
        vm.onLatitud("-33,69")
        vm.onLongitud("-71.21")
        vm.guardar()
        assertEquals("Debe comenzar con G2-", vm.uiState.value.codigoError) // regla de negocio

        vm.onCodigo("G2-BB-04")
        vm.guardar()
        assertTrue(vm.uiState.value.guardado)
        coVerify { repo.crearPunto(match { it.codigo == "G2-BB-04" && it.latitud == -33.69 && it.granjaId == "G2" }) }
    }

    @Test
    fun editarPuntoCargaLosDatosYMuestraErrorDelServidor() {
        coEvery { repo.obtenerPunto("G1-BB-02") } returns Datos.punto()
        coEvery { repo.actualizarPunto(any()) } returns ResultadoApi.Error(404, "No existe el punto G1-BB-02")
        val vm = formulario("G1-BB-02")

        val s = vm.uiState.value
        assertTrue(s.esEdicion)
        assertEquals("Galpón 2", s.galpon)
        assertEquals("G1", s.granjaSeleccionada?.id)

        vm.guardar()
        assertEquals("No existe el punto G1-BB-02", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.guardado)
    }

    // ---------- Resumen de jefatura ----------

    @Test
    fun resumenCalculaIndicadores() = runTest(reglaMain.dispatcher) {
        val alertas = mockk<AlertaRepository>()
        every { alertas.observarAlertas(any()) } returns flowOf(
            listOf(
                Datos.alertaConPunto(Datos.alerta(1, 1.5)),
                Datos.alertaConPunto(Datos.alerta(2, 5.5)),
                Datos.alertaConPunto(Datos.alerta(3, 1.0, EstadoAlerta.CERRADA))
            )
        )
        every { repo.observarEstadisticas(any(), any()) } returns flowOf(
            listOf(
                EstadisticaPunto("G1-BB-02", "Granja El Peumo", 3.0, 1.5, 4.5, 10),
                EstadisticaPunto("G1-LD-01", "Granja El Peumo", 4.0, 3.5, 4.5, 30),
                EstadisticaPunto("G2-LD-01", "Granja Los Aromos", 5.0, 4.0, 5.5, 10)
            )
        )
        val vm = ResumenViewModel(auth, repo, alertas)
        backgroundScope.launch { vm.uiState.collect {} }

        val s = vm.uiState.value
        assertEquals(3, s.totalPuntos)
        assertEquals(33, s.porcentajeNormal)
        assertEquals(1, s.criticasAbiertas)
        assertEquals(1, s.advertenciasAbiertas)
        assertEquals((3.0 * 10 + 4.0 * 30 + 5.0 * 10) / 50, s.promedioGeneral!!, 0.001)
        assertEquals(2, s.porGranja.size)
        assertEquals(3.75, s.porGranja.first().promedio, 0.001)
        assertEquals(1, s.cantidad(EstadoCloro.CRITICO))

        vm.cambiarPeriodo(Periodo.HORAS_24)
        assertEquals(Periodo.HORAS_24, vm.uiState.value.periodo)
    }

    @Test
    fun resumenVacio() = runTest(reglaMain.dispatcher) {
        val alertas = mockk<AlertaRepository>()
        every { alertas.observarAlertas(any()) } returns flowOf(emptyList())
        every { repo.observarPuntos(any()) } returns flowOf(emptyList())
        every { repo.observarEstadisticas(any(), any()) } returns flowOf(emptyList())
        val vm = ResumenViewModel(auth, repo, alertas)
        backgroundScope.launch { vm.uiState.collect {} }
        assertEquals(0, vm.uiState.value.porcentajeNormal)
        assertNull(vm.uiState.value.promedioGeneral)
    }

    // ---------- Perfil ----------

    @Test
    fun perfilSincronizaYCierraSesion() = runTest(reglaMain.dispatcher) {
        val vm = PerfilViewModel(auth, repo)
        backgroundScope.launch { vm.uiState.collect {} }
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        assertEquals(1, vm.uiState.value.pendientes)
        assertEquals(2, vm.uiState.value.granjas.size)

        coEvery { repo.sincronizar(any(), false) } returns ResultadoSincronizacion.Exito(0, 1, 0)
        vm.sincronizar()
        coEvery { repo.sincronizar(any(), false) } returns ResultadoSincronizacion.SinConexion
        vm.sincronizar()
        coEvery { repo.sincronizar(any(), false) } returns ResultadoSincronizacion.Error("falla")
        vm.sincronizar()
        assertEquals(3, mensajes.size)
        assertTrue(mensajes.first().contains("1 medición"))

        vm.cerrarSesion()
        coVerify { auth.logout() }
        assertTrue(vm.uiState.value.sesionCerrada)
    }

    @Test
    fun editarPerfilValidaYGuarda() = runTest(reglaMain.dispatcher) {
        val vm = PerfilViewModel(auth, repo)
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        vm.abrirEdicion()
        assertTrue(vm.formulario.value.abierto)
        assertEquals("Rodrigo Silva", vm.formulario.value.nombre)

        // Nombre inválido: no se llama al servidor
        vm.onNombreChange("R2")
        vm.guardarPerfil()
        assertNotNull(vm.formulario.value.errorNombre)
        coVerify(exactly = 0) { auth.actualizarPerfil(any(), any(), any()) }

        // El servidor dice que la contraseña actual no es correcta: el error va en ese campo
        coEvery { auth.actualizarPerfil(any(), any(), any()) } returns ResultadoApi.Error(400, "La contraseña actual no es correcta")
        vm.onNombreChange("Rodrigo Silva Pérez")
        vm.onPasswordActualChange("otra123")
        vm.onPasswordNuevaChange("Nueva456")
        vm.onConfirmacionChange("Nueva456")
        vm.guardarPerfil()
        assertEquals("La contraseña actual no es correcta", vm.formulario.value.errorPasswordActual)

        // Todo correcto: guarda y cierra el formulario
        coEvery { auth.actualizarPerfil(any(), any(), any()) } returns ResultadoApi.Exito(Datos.supervisor)
        vm.onPasswordActualChange("Cloro123")
        vm.guardarPerfil()
        coVerify { auth.actualizarPerfil("Rodrigo Silva Pérez", "Cloro123", "Nueva456") }
        assertFalse(vm.formulario.value.abierto)
        assertEquals("Perfil y contraseña actualizados", mensajes.last())
    }
}
