package cl.duoc.cloroenlinea.ui

import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.UsuarioRepository
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.ui.screens.usuarios.AdminUsuariosViewModel
import cl.duoc.cloroenlinea.ui.screens.usuarios.EdicionUsuario
import cl.duoc.cloroenlinea.util.Datos
import cl.duoc.cloroenlinea.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Gestión de usuarios por el administrador: el repositorio (ms-usuarios) se simula con MockK. */
class AdminUsuariosViewModelTest {

    @get:Rule val reglaMain = MainDispatcherRule()

    private val auth = mockk<AuthRepository>()
    private val repo = mockk<UsuarioRepository>()
    private val lista = listOf(
        Datos.usuarioDto(1, Rol.OPERARIO),
        Datos.usuarioDto(10, Rol.SUPERVISOR),
        Datos.usuarioDto(16, Rol.ADMINISTRADOR)
    )

    @Before
    fun preparar() {
        every { auth.sesion } returns MutableStateFlow<UsuarioSesion?>(Datos.administrador)
        coEvery { repo.listar() } returns ResultadoApi.Exito(lista)
    }

    @Test
    fun cargaYFiltraPorRol() {
        val vm = AdminUsuariosViewModel(auth, repo)
        val s = vm.uiState.value
        assertFalse(s.cargando)
        assertEquals(3, s.visibles.size)
        assertEquals(1, s.cantidad(Rol.SUPERVISOR))
        assertFalse(s.puedeEditar(lista[2]))  // es el propio administrador
        assertTrue(s.puedeEditar(lista[0]))

        vm.filtrar(Rol.OPERARIO)
        assertEquals(listOf(1L), vm.uiState.value.visibles.map { it.id })
        vm.filtrar(null)
        assertEquals(3, vm.uiState.value.visibles.size)
    }

    @Test
    fun errorAlCargar() {
        coEvery { repo.listar() } returns ResultadoApi.Error(403, "Solo un administrador puede gestionar usuarios")
        val vm = AdminUsuariosViewModel(auth, repo)
        assertEquals("Solo un administrador puede gestionar usuarios", vm.uiState.value.error)

        coEvery { repo.listar() } returns ResultadoApi.Exito(lista)
        vm.cargar()
        assertNull(vm.uiState.value.error)
        assertEquals(3, vm.uiState.value.usuarios.size)
    }

    @Test
    fun cambiarRolYDesactivar() = runTest(reglaMain.dispatcher) {
        coEvery { repo.actualizar(1, Rol.SUPERVISOR, false) } returns
            ResultadoApi.Exito(Datos.usuarioDto(1, Rol.SUPERVISOR, activo = false))
        val vm = AdminUsuariosViewModel(auth, repo)
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        vm.editar(lista[2]) // no puede editarse a sí mismo
        assertNull(vm.uiState.value.edicion)

        vm.editar(lista[0])
        assertEquals(EdicionUsuario(1, Rol.OPERARIO, true), vm.uiState.value.edicion)
        vm.onRol(Rol.SUPERVISOR)
        vm.onActivo(false)
        vm.guardarEdicion()

        coVerify { repo.actualizar(1, Rol.SUPERVISOR, false) }
        assertNull(vm.uiState.value.edicion)
        assertEquals(Rol.SUPERVISOR, vm.uiState.value.usuarios.first().rol)
        assertEquals("Usuario 1: Supervisor (desactivado)", mensajes.last())
    }

    @Test
    fun errorAlGuardarYCancelar() = runTest(reglaMain.dispatcher) {
        coEvery { repo.actualizar(any(), any(), any()) } returns ResultadoApi.SinConexion
        val vm = AdminUsuariosViewModel(auth, repo)
        val mensajes = mutableListOf<String>()
        backgroundScope.launch { vm.mensajes.collect { mensajes += it } }

        vm.guardarEdicion() // sin edición abierta no hace nada
        coVerify(exactly = 0) { repo.actualizar(any(), any(), any()) }

        vm.editar(lista[1])
        vm.guardarEdicion()
        assertTrue(mensajes.last().contains("No hay conexión"))
        assertFalse(vm.uiState.value.guardando)

        vm.cancelarEdicion()
        assertNull(vm.uiState.value.edicion)
    }
}
