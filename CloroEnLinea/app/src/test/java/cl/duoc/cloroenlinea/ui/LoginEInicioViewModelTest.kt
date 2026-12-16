package cl.duoc.cloroenlinea.ui

import cl.duoc.cloroenlinea.data.local.DatosIniciales
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoLogin
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.ui.navigation.NavegacionViewModel
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import cl.duoc.cloroenlinea.ui.screens.inicio.InicioViewModel
import cl.duoc.cloroenlinea.ui.screens.login.LoginViewModel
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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas de ViewModels: se MOCKEA el repositorio y se verifica el StateFlow que ve la pantalla.
 * MainDispatcherRule reemplaza el hilo principal de Android por uno de prueba.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginEInicioViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()

    @Test
    fun loginConCamposVaciosMuestraErroresYNoLlamaAlRepositorio() {
        val vm = LoginViewModel(auth)
        vm.iniciarSesion()

        val s = vm.uiState.value
        assertEquals("El correo es obligatorio", s.emailError)
        assertEquals("La contraseña es obligatoria", s.passwordError)
        assertEquals(1, s.intentosFallidos)  // dispara la animación de sacudir
        assertTrue(s.validarEnVivo)
        coVerify(exactly = 0) { auth.login(any(), any()) }

        vm.onEmailChange("malo")  // validación en vivo después del primer intento
        assertNotNull(vm.uiState.value.emailError)
        vm.onPasswordChange("Cloro123")
        assertNull(vm.uiState.value.passwordError)
    }

    @Test
    fun loginExitoso() {
        coEvery { auth.login("operario@cloro.cl", "Cloro123") } returns ResultadoLogin.Exito(Datos.operario)
        val vm = LoginViewModel(auth)
        vm.usarCuentaDemo("operario@cloro.cl")
        vm.alternarMostrarPassword()
        assertTrue(vm.uiState.value.mostrarPassword)

        vm.iniciarSesion()

        assertTrue(vm.uiState.value.loginExitoso)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun loginConCredencialesInvalidas() {
        coEvery { auth.login(any(), any()) } returns ResultadoLogin.CredencialesInvalidas
        val vm = LoginViewModel(auth)
        vm.onEmailChange("operario@cloro.cl")
        vm.onPasswordChange("otraClave")
        vm.iniciarSesion()

        assertEquals("Correo o contraseña incorrectos", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.loginExitoso)
        vm.onEmailChange("operario@cloro.cl ")
        assertNull(vm.uiState.value.errorGeneral) // al escribir se limpia el error
    }

    @Test
    fun loginRechazadoMuestraElMensajeDelServidor() {
        coEvery { auth.login(any(), any()) } returns ResultadoLogin.Rechazado("Tu cuenta está desactivada. Contacta al administrador.")
        val vm = LoginViewModel(auth)
        vm.usarCuentaDemo("operario@cloro.cl")
        vm.iniciarSesion()
        assertEquals("Tu cuenta está desactivada. Contacta al administrador.", vm.uiState.value.errorGeneral)
        assertEquals(1, vm.uiState.value.intentosFallidos)
    }

    @Test
    fun inicioVaAPuntosSiHaySesionOALoginSiNo() = runTest(reglaMain.dispatcher) {
        val datos = mockk<DatosIniciales>(relaxed = true)
        coEvery { auth.restaurarSesion() } returns true
        val conSesion = InicioViewModel(datos, auth)
        advanceTimeBy(InicioViewModel.TIEMPO_MINIMO_MS + 1)
        assertEquals(Rutas.PUNTOS, conSesion.destino.value)
        coVerify { datos.cargarSiEsNecesario() }

        coEvery { auth.restaurarSesion() } returns false
        val sinSesion = InicioViewModel(datos, auth)
        assertNull(sinSesion.destino.value) // aún muestra la animación
        advanceTimeBy(InicioViewModel.TIEMPO_MINIMO_MS + 1)
        assertEquals(Rutas.LOGIN, sinSesion.destino.value)
    }

    @Test
    fun barraInferiorCuentaLasAlertasDelUsuario() = runTest(reglaMain.dispatcher) {
        val sesion = MutableStateFlow<UsuarioSesion?>(null)
        every { auth.sesion } returns sesion
        val alertas = mockk<AlertaRepository>()
        every { alertas.observarCantidadAbiertas(listOf("G1")) } returns flowOf(3)
        val vm = NavegacionViewModel(auth, alertas)
        backgroundScope.launch { vm.alertasAbiertas.collect {} }

        assertEquals(0, vm.alertasAbiertas.value)
        sesion.value = Datos.operario
        assertEquals(3, vm.alertasAbiertas.value)
    }
}
