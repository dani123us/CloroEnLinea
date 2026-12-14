package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.SesionManager
import cl.duoc.cloroenlinea.data.local.dao.UsuarioDao
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.domain.Seguridad
import cl.duoc.cloroenlinea.domain.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas del login. Se MOCKEAN el DAO de usuarios (base de datos) y el SesionManager (DataStore):
 * así la prueba no necesita un teléfono ni una base real.
 */
class AuthRepositoryTest {

    private val usuarioDao = mockk<UsuarioDao>()
    private val sesionManager = mockk<SesionManager>(relaxed = true)
    private lateinit var repo: AuthRepository

    private val camila = UsuarioEntity(1, "Camila Rojas", "operario@cloro.cl", Seguridad.hashPassword("operario@cloro.cl", "Cloro123"), Rol.OPERARIO)

    @Before
    fun preparar() {
        coEvery { usuarioDao.buscarPorEmail(any()) } returns null
        coEvery { usuarioDao.buscarPorEmail("operario@cloro.cl") } returns camila
        coEvery { usuarioDao.obtenerPorId(1) } returns camila
        coEvery { usuarioDao.obtenerGranjasDeUsuario(1) } returns listOf("G1")
        repo = AuthRepository(usuarioDao, sesionManager)
    }

    @Test
    fun loginCorrectoGuardaLaSesion() = runTest {
        val r = repo.login(" Operario@Cloro.cl ", "Cloro123")

        assertTrue(r is ResultadoLogin.Exito)
        assertEquals(listOf("G1"), repo.sesion.value?.granjaIds)
        coVerify { sesionManager.guardarUsuarioId(1) }
    }

    @Test
    fun contrasenaIncorrectaOUsuarioInexistente() = runTest {
        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("operario@cloro.cl", "otra123"))
        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("nadie@cloro.cl", "Cloro123"))
        assertNull(repo.sesion.value)
    }

    @Test
    fun restaurarSesionDesdeDataStore() = runTest {
        coEvery { sesionManager.obtenerUsuarioId() } returns 1
        assertTrue(repo.restaurarSesion())
        assertEquals("Camila Rojas", repo.sesion.value?.nombre)
        assertTrue(repo.restaurarSesion()) // ya está en memoria
    }

    @Test
    fun sinSesionGuardada() = runTest {
        coEvery { sesionManager.obtenerUsuarioId() } returns null
        assertFalse(repo.restaurarSesion())

        coEvery { sesionManager.obtenerUsuarioId() } returns 99
        coEvery { usuarioDao.obtenerPorId(99) } returns null
        assertFalse(repo.restaurarSesion())
    }

    @Test
    fun logoutBorraLaSesion() = runTest {
        repo.login("operario@cloro.cl", "Cloro123")
        repo.logout()
        assertNull(repo.sesion.value)
        coVerify { sesionManager.cerrarSesion() }
    }
}
