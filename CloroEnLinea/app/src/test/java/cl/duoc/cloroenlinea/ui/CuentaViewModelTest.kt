package cl.duoc.cloroenlinea.ui

import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.ui.screens.cuenta.PasoRecuperacion
import cl.duoc.cloroenlinea.ui.screens.cuenta.RecuperarViewModel
import cl.duoc.cloroenlinea.ui.screens.cuenta.RegistroViewModel
import cl.duoc.cloroenlinea.util.Datos
import cl.duoc.cloroenlinea.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Registro de usuario y recuperación de contraseña: validaciones y respuesta del microservicio. */
class CuentaViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()
    private val g2 = GranjaEntity("G2", "Granja Los Aromos", "San Pedro")

    @Before
    fun preparar() {
        coEvery { auth.granjasDisponibles() } returns listOf(GranjaEntity("G1", "Granja El Peumo", "Melipilla"), g2)
    }

    // ---------- Registro ----------

    @Test
    fun registroValidaCadaCampo() {
        val vm = RegistroViewModel(auth)
        assertEquals(2, vm.uiState.value.granjas.size)

        vm.registrar()
        val e = vm.uiState.value
        listOf(e.nombreError, e.emailError, e.passwordError, e.confirmacionError, e.granjaError, e.preguntaError, e.respuestaError)
            .forEach { assertNotNull(it) }
        assertEquals(1, e.intentosFallidos)
        coVerify(exactly = 0) { auth.registrar(any(), any(), any(), any(), any(), any()) }

        vm.onNombre("Ana Pérez")
        assertNull(vm.uiState.value.nombreError) // al escribir se limpia el error del campo
        vm.onPassword("Clave123")
        vm.onConfirmacion("Clave124")
        vm.registrar()
        assertEquals("Las contraseñas no coinciden", vm.uiState.value.confirmacionError)
    }

    private fun formularioCompleto(vm: RegistroViewModel) {
        vm.onNombre("Ana Pérez")
        vm.onEmail("ana@cloro.cl")
        vm.onGranja(g2)
        vm.onPassword("Clave123")
        vm.onConfirmacion("Clave123")
        vm.alternarMostrarPassword()
        vm.onPregunta(RegistroViewModel.PREGUNTAS.first())
        vm.onRespuesta("Firulais")
    }

    @Test
    fun registroExitoso() {
        coEvery { auth.registrar(any(), any(), any(), any(), any(), any()) } returns ResultadoApi.Exito(Datos.usuarioDto(17))
        val vm = RegistroViewModel(auth)
        formularioCompleto(vm)
        assertTrue(vm.uiState.value.mostrarPassword)

        vm.registrar()

        assertTrue(vm.uiState.value.registrado)
        assertFalse(vm.uiState.value.guardando)
        coVerify { auth.registrar("Ana Pérez", "ana@cloro.cl", "Clave123", "G2", RegistroViewModel.PREGUNTAS.first(), "Firulais") }
    }

    @Test
    fun registroRechazadoPorElServidor() {
        coEvery { auth.registrar(any(), any(), any(), any(), any(), any()) } returns
            ResultadoApi.Error(409, "Ya existe una cuenta con el correo ana@cloro.cl")
        val vm = RegistroViewModel(auth)
        formularioCompleto(vm)
        vm.registrar()
        assertEquals("Ya existe una cuenta con el correo ana@cloro.cl", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.registrado)

        coEvery { auth.registrar(any(), any(), any(), any(), any(), any()) } returns ResultadoApi.SinConexion
        vm.registrar()
        assertTrue(vm.uiState.value.errorGeneral!!.contains("No hay conexión"))
        vm.onEmail("otra@cloro.cl")
        assertNull(vm.uiState.value.errorGeneral)
    }

    // ---------- Recuperación de contraseña ----------

    @Test
    fun recuperacionCompletaEnTresPasos() {
        coEvery { auth.obtenerPregunta("operario@cloro.cl") } returns ResultadoApi.Exito("¿Mascota?")
        coEvery { auth.recuperarPassword("operario@cloro.cl", "cloro", "Nueva123") } returns ResultadoApi.Exito(Unit)
        val vm = RecuperarViewModel(auth)

        vm.buscarPregunta()
        assertNotNull(vm.uiState.value.emailError) // correo vacío
        assertEquals(PasoRecuperacion.CORREO, vm.uiState.value.paso)

        vm.onEmail("operario@cloro.cl")
        vm.buscarPregunta()
        assertEquals(PasoRecuperacion.RESPUESTA, vm.uiState.value.paso)
        assertEquals("¿Mascota?", vm.uiState.value.pregunta)

        vm.cambiarPassword() // todo vacío
        assertNotNull(vm.uiState.value.respuestaError)
        assertNotNull(vm.uiState.value.passwordError)
        assertNotNull(vm.uiState.value.confirmacionError)

        vm.onRespuesta("cloro")
        vm.onNuevaPassword("Nueva123")
        vm.onConfirmacion("Nueva123")
        vm.alternarMostrarPassword()
        vm.cambiarPassword()
        assertEquals(PasoRecuperacion.LISTO, vm.uiState.value.paso)
    }

    @Test
    fun recuperacionConErroresDelServidor() {
        coEvery { auth.obtenerPregunta(any()) } returns ResultadoApi.Error(404, "No existe una cuenta con ese correo")
        val vm = RecuperarViewModel(auth)
        vm.onEmail("nadie@cloro.cl")
        vm.buscarPregunta()
        assertEquals("No existe una cuenta con ese correo", vm.uiState.value.errorGeneral)
        assertEquals(PasoRecuperacion.CORREO, vm.uiState.value.paso)

        coEvery { auth.obtenerPregunta(any()) } returns ResultadoApi.Exito("¿Mascota?")
        coEvery { auth.recuperarPassword(any(), any(), any()) } returns ResultadoApi.Error(400, "La respuesta de seguridad no es correcta")
        vm.onEmail("operario@cloro.cl")
        vm.buscarPregunta()
        vm.onRespuesta("perro")
        vm.onNuevaPassword("Nueva123")
        vm.onConfirmacion("Nueva123")
        vm.cambiarPassword()
        assertEquals("La respuesta de seguridad no es correcta", vm.uiState.value.errorGeneral)
        assertEquals(PasoRecuperacion.RESPUESTA, vm.uiState.value.paso)

        vm.cambiarCorreo()
        assertEquals(PasoRecuperacion.CORREO, vm.uiState.value.paso)
        assertEquals("operario@cloro.cl", vm.uiState.value.email) // se conserva el correo escrito
    }
}
