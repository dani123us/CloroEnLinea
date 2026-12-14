package cl.duoc.cloroenlinea.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoCierre
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import cl.duoc.cloroenlinea.ui.screens.alertas.AlertasViewModel
import cl.duoc.cloroenlinea.ui.screens.alertas.DetalleAlertaViewModel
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
class AlertasViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()
    private val alertas = mockk<AlertaRepository>()
    private val mediciones = mockk<MedicionRepository>()
    private val sesion = MutableStateFlow<UsuarioSesion?>(Datos.operario)
    private val acciones = MutableStateFlow<List<AccionCorrectivaEntity>>(emptyList())

    @Before
    fun preparar() {
        every { auth.sesion } returns sesion
        coEvery { alertas.actualizarAlertas(any()) } returns ResultadoApi.Exito(0)
        every { alertas.observarAlertas(any()) } returns flowOf(
            listOf(Datos.alertaConPunto(Datos.alerta(1)), Datos.alertaConPunto(Datos.alerta(2, estado = EstadoAlerta.CERRADA)))
        )
        every { alertas.observarAlerta(1) } returns flowOf(Datos.alertaConPunto(Datos.alerta(1, fecha = 1_000)))
        every { alertas.observarAcciones(1) } returns acciones
        every { mediciones.observarUltimaMedicion("G1-BB-02") } returns flowOf(Datos.medicion(4.0, fecha = 5_000))
        coEvery { alertas.cargarAcciones(1) } returns ResultadoApi.Exito(Unit)
    }

    // ---------- Lista ----------

    @Test
    fun listaSeparaAbiertasYCerradasYSeActualizaDesdeElServidor() = runTest(reglaMain.dispatcher) {
        val vm = AlertasViewModel(auth, alertas)
        backgroundScope.launch { vm.uiState.collect {} }
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        assertEquals(1, vm.uiState.value.abiertas.size)
        assertEquals(1, vm.uiState.value.cerradas.size)
        assertEquals(1L, vm.uiState.value.visibles.single().alerta.id)
        vm.cambiarPestana(EstadoAlerta.CERRADA)
        assertEquals(2L, vm.uiState.value.visibles.single().alerta.id)
        coVerify { alertas.actualizarAlertas(listOf("G1")) }

        coEvery { alertas.actualizarAlertas(any()) } returns ResultadoApi.SinConexion
        vm.actualizar()
        assertEquals(1, mensajes.size)
    }

    // ---------- Detalle: CRUD de acciones y cierre ----------

    private fun TestScope.detalle(): Pair<DetalleAlertaViewModel, MutableList<String>> {
        val vm = DetalleAlertaViewModel(SavedStateHandle(mapOf(Rutas.ARG_ALERTA to 1L)), alertas, mediciones, auth)
        backgroundScope.launch { vm.uiState.collect {} }
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }
        return vm to mensajes
    }

    @Test
    fun estadoDerivadoYPermisos() = runTest(reglaMain.dispatcher) {
        val (vm, _) = detalle()
        val s = vm.uiState.value
        assertTrue(s.abierta)
        assertTrue(s.puedeRegistrarAccion)
        assertFalse(s.puedeCerrar)           // operario no cierra
        assertTrue(s.verificacionNormal)     // última medición 4,0 posterior a la alerta
        assertTrue(s.puedeModificar(Datos.accion(usuarioId = 1)))   // es el autor
        assertFalse(s.puedeModificar(Datos.accion(usuarioId = 99)))  // no es el autor

        sesion.value = Datos.supervisor
        assertTrue(vm.uiState.value.puedeCerrar)
        assertTrue(vm.uiState.value.puedeModificar(Datos.accion(usuarioId = 99)))
    }

    @Test
    fun crearAccionValidaYLlamaAlRepositorio() = runTest(reglaMain.dispatcher) {
        coEvery { alertas.registrarAccion(any(), any(), any(), any(), any()) } returns ResultadoApi.Exito(Unit)
        val (vm, mensajes) = detalle()

        vm.guardarAccion()
        assertNotNull(vm.uiState.value.formulario.tipoError)
        assertNotNull(vm.uiState.value.formulario.descripcionError)
        vm.onDescripcion("corto")
        assertNotNull(vm.uiState.value.formulario.descripcionError)

        vm.onTipoAccion("Purga o lavado de línea")
        vm.onDescripcion("Se purgó la línea completa")
        vm.onFotoTomada("/no/existe.jpg")
        vm.guardarAccion()

        coVerify { alertas.registrarAccion(1, "Purga o lavado de línea", "Se purgó la línea completa", "/no/existe.jpg", Datos.operario) }
        assertNull(vm.uiState.value.formulario.tipoAccion) // formulario limpio
        assertEquals("Acción correctiva registrada", mensajes.last())
    }

    @Test
    fun editarYEliminarAccion() = runTest(reglaMain.dispatcher) {
        val accion = Datos.accion()
        acciones.value = listOf(accion)
        coEvery { alertas.editarAccion(any(), any(), any(), any()) } returns ResultadoApi.Exito(Unit)
        coEvery { alertas.eliminarAccion(7) } returns ResultadoApi.Exito(Unit)
        val (vm, mensajes) = detalle()

        vm.editarAccion(accion)
        assertTrue(vm.uiState.value.formulario.esEdicion)
        vm.onDescripcion("Se ajustó la bomba dosificadora")
        vm.guardarAccion()
        coVerify { alertas.editarAccion(accion, accion.tipoAccion, "Se ajustó la bomba dosificadora", null) }
        assertEquals("Acción correctiva actualizada", mensajes.last())

        vm.editarAccion(accion)
        vm.pedirEliminar(accion)
        assertEquals(accion, vm.uiState.value.accionAEliminar)
        vm.confirmarEliminar()
        assertNull(vm.uiState.value.accionAEliminar)
        assertFalse(vm.uiState.value.formulario.esEdicion) // se canceló la edición de la acción eliminada
        assertEquals("Acción correctiva eliminada", mensajes.last())

        vm.pedirEliminar(accion)
        vm.cancelarEliminar()
        assertNull(vm.uiState.value.accionAEliminar)
        vm.confirmarEliminar() // no hace nada si no hay acción seleccionada
    }

    @Test
    fun errorDelServidorAlGuardarMantieneElFormulario() = runTest(reglaMain.dispatcher) {
        coEvery { alertas.registrarAccion(any(), any(), any(), any(), any()) } returns ResultadoApi.Error(409, "La alerta está cerrada")
        coEvery { alertas.cargarAcciones(1) } returns ResultadoApi.SinConexion
        val (vm, mensajes) = detalle()
        vm.onTipoAccion("Purga o lavado de línea")
        vm.onDescripcion("Se purgó la línea completa")
        vm.guardarAccion()

        assertEquals("La alerta está cerrada", mensajes.last())
        assertEquals("Purga o lavado de línea", vm.uiState.value.formulario.tipoAccion)
        vm.quitarFoto()
        vm.cancelarEdicion()
        vm.mostrarMensaje("hola")
        assertEquals("hola", mensajes.last())
    }

    @Test
    fun cierreDeAlertaMuestraElMensajeDelServidor() = runTest(reglaMain.dispatcher) {
        sesion.value = Datos.supervisor
        val (vm, mensajes) = detalle()

        vm.abrirDialogoCierre()
        assertTrue(vm.uiState.value.cierre.visible)
        vm.confirmarCierre()
        assertNotNull(vm.uiState.value.cierre.error) // comentario vacío
        vm.onComentarioCierre("Verificado en terreno")
        assertNull(vm.uiState.value.cierre.error)

        val casos = listOf(
            ResultadoCierre.Rechazada("Primero registra al menos una acción correctiva") to "Primero registra al menos una acción correctiva",
            ResultadoCierre.SinConexion to "Sin conexión con ms-alertas. Intenta nuevamente.",
            ResultadoCierre.SinPermiso to "Solo un supervisor puede cerrar alertas",
            ResultadoCierre.Cerrada to "Alerta cerrada correctamente"
        )
        casos.forEach { (resultado, esperado) ->
            coEvery { alertas.cerrarAlerta(1, Datos.supervisor, any()) } returns resultado
            vm.abrirDialogoCierre()
            vm.onComentarioCierre("Verificado en terreno")
            vm.confirmarCierre()
            assertEquals(esperado, mensajes.last())
            assertFalse(vm.uiState.value.cierre.visible)
        }
        vm.abrirDialogoCierre()
        vm.cancelarCierre()
        assertFalse(vm.uiState.value.cierre.visible)
    }
}
