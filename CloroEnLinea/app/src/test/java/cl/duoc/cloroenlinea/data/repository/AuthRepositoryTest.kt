package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.SesionManager
import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.local.dao.UsuarioDao
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.UsuariosApiService
import cl.duoc.cloroenlinea.data.remote.dto.PreguntaDto
import cl.duoc.cloroenlinea.domain.Seguridad
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.util.Datos
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/**
 * Pruebas de autenticación. Se MOCKEAN el DAO (Room), el SesionManager (DataStore) y la API de
 * ms-usuarios (Retrofit): así la prueba no necesita teléfono, base de datos ni servidor.
 */
class AuthRepositoryTest {

    private val usuarioDao = mockk<UsuarioDao>(relaxUnitFun = true)
    private val granjaDao = mockk<GranjaDao>()
    private val sesionManager = mockk<SesionManager>(relaxed = true)
    private val api = mockk<UsuariosApiService>()
    private lateinit var repo: AuthRepository

    private val hashCamila = Seguridad.hashPassword("operario@cloro.cl", "Cloro123")
    private val camila = UsuarioEntity(1, "Camila Rojas", "operario@cloro.cl", hashCamila, Rol.OPERARIO)

    @Before
    fun preparar() {
        coEvery { usuarioDao.buscarPorEmail(any()) } returns null
        coEvery { usuarioDao.buscarPorEmail("operario@cloro.cl") } returns camila
        coEvery { usuarioDao.obtenerPorId(1) } returns camila
        coEvery { usuarioDao.obtenerGranjasDeUsuario(1) } returns listOf("G1")
        coEvery { granjaDao.obtenerIdsGranjas() } returns listOf("G1", "G2", "G3")
        coEvery { api.login(any()) } throws IOException("sin red") // por defecto: servidor apagado
        repo = AuthRepository(usuarioDao, granjaDao, sesionManager, api)
    }

    // ---------- Login contra ms-usuarios ----------

    @Test
    fun loginRemotoGuardaCopiaLocalYSesion() = runTest {
        coEvery { api.login(any()) } returns Datos.usuarioDto(1, Rol.OPERARIO, granjas = listOf("G1", "G9"))

        val r = repo.login(" Operario@Cloro.cl ", "Cloro123")

        assertTrue(r is ResultadoLogin.Exito && !r.sinConexion)
        coVerify { api.login(match { it.email == "operario@cloro.cl" }) }
        // G9 no existe en la base local: se descarta para no romper la clave foránea
        coVerify { usuarioDao.guardarUsuario(match { it.passwordHash == hashCamila }, listOf("G1")) }
        coVerify { sesionManager.guardarUsuarioId(1) }
        assertEquals(listOf("G1"), repo.sesion.value?.granjaIds)
    }

    @Test
    fun loginRemotoRechazado() = runTest {
        coEvery { api.login(any()) } throws Datos.errorHttp(401, "Correo o contraseña incorrectos")
        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("operario@cloro.cl", "otra123"))

        coEvery { api.login(any()) } throws Datos.errorHttp(403, "Tu cuenta está desactivada")
        assertEquals(ResultadoLogin.Rechazado("Tu cuenta está desactivada"), repo.login("operario@cloro.cl", "Cloro123"))
        assertNull(repo.sesion.value)
    }

    @Test
    fun sinConexionSeValidaContraLaCopiaLocal() = runTest {
        val r = repo.login("operario@cloro.cl", "Cloro123")
        assertTrue(r is ResultadoLogin.Exito && r.sinConexion)

        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("operario@cloro.cl", "otra123"))
        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("nadie@cloro.cl", "Cloro123"))
    }

    // ---------- Registro y recuperación ----------

    @Test
    fun registroExitosoGuardaCopiaLocal() = runTest {
        coEvery { granjaDao.obtenerGranjas() } returns listOf(GranjaEntity("G1", "Granja El Peumo", "Melipilla"))
        coEvery { api.registrar(any()) } returns Datos.usuarioDto(17, Rol.OPERARIO, granjas = listOf("G2"))

        assertEquals(1, repo.granjasDisponibles().size)
        val r = repo.registrar(" Ana Pérez ", "Ana@Cloro.cl", "secreta1", "G2", "¿Mascota?", " Firulais ")

        assertTrue(r is ResultadoApi.Exito)
        coVerify {
            api.registrar(match { it.nombre == "Ana Pérez" && it.email == "ana@cloro.cl" && it.respuesta == "Firulais" })
        }
        coVerify { usuarioDao.guardarUsuario(match { it.id == 17L }, listOf("G2")) }
    }

    @Test
    fun registroConCorreoRepetidoNoGuardaNada() = runTest {
        coEvery { api.registrar(any()) } throws Datos.errorHttp(409, "Ya existe una cuenta con el correo ana@cloro.cl")
        val r = repo.registrar("Ana", "ana@cloro.cl", "secreta1", "G1", "p", "r")
        assertEquals(ResultadoApi.Error(409, "Ya existe una cuenta con el correo ana@cloro.cl"), r)
        coVerify(exactly = 0) { usuarioDao.guardarUsuario(any(), any()) }
    }

    @Test
    fun preguntaDeSeguridad() = runTest {
        coEvery { api.pregunta("operario@cloro.cl") } returns PreguntaDto("operario@cloro.cl", "¿Mascota?")
        assertEquals(ResultadoApi.Exito("¿Mascota?"), repo.obtenerPregunta(" Operario@cloro.cl"))

        coEvery { api.pregunta("nadie@cloro.cl") } throws Datos.errorHttp(404, "No existe una cuenta con ese correo")
        assertEquals(ResultadoApi.Error(404, "No existe una cuenta con ese correo"), repo.obtenerPregunta("nadie@cloro.cl"))

        coEvery { api.pregunta(any()) } throws IOException()
        assertEquals(ResultadoApi.SinConexion, repo.obtenerPregunta("operario@cloro.cl"))
    }

    @Test
    fun recuperarActualizaLaContrasenaLocal() = runTest {
        coEvery { api.recuperar(any()) } returns Response.success(204, Unit)
        assertTrue(repo.recuperarPassword("operario@cloro.cl", " cloro ", "Nueva123") is ResultadoApi.Exito)
        coVerify { api.recuperar(match { it.respuesta == "cloro" && it.nuevaPassword == "Nueva123" }) }
        coVerify { usuarioDao.actualizarPassword("operario@cloro.cl", Seguridad.hashPassword("operario@cloro.cl", "Nueva123")) }
    }

    @Test
    fun recuperarConRespuestaIncorrectaNoCambiaNada() = runTest {
        coEvery { api.recuperar(any()) } throws Datos.errorHttp(400, "La respuesta de seguridad no es correcta")
        val r = repo.recuperarPassword("operario@cloro.cl", "perro", "Nueva123")
        assertEquals(ResultadoApi.Error(400, "La respuesta de seguridad no es correcta"), r)
        coVerify(exactly = 0) { usuarioDao.actualizarPassword(any(), any()) }
    }

    // ---------- Sesión ----------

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

    // ---------- Modificación de perfil ----------

    @Test
    fun modificarPerfilActualizaServidorCopiaLocalYSesion() = runTest {
        coEvery { api.login(any()) } returns Datos.usuarioDto(1, Rol.OPERARIO)
        repo.login("operario@cloro.cl", "Cloro123")
        coEvery { api.actualizarPerfil(1, 1, any()) } returns Datos.usuarioDto(1, Rol.OPERARIO)

        val r = repo.actualizarPerfil("Camila Rojas Soto", "Cloro123", "Nueva456")

        assertTrue(r is ResultadoApi.Exito)
        coVerify { api.actualizarPerfil(1, 1, match { it.passwordNueva == "Nueva456" && it.nombre == "Camila Rojas Soto" }) }
        coVerify { usuarioDao.guardarUsuario(match { it.passwordHash == Seguridad.hashPassword("operario@cloro.cl", "Nueva456") }, any()) }
    }

    @Test
    fun modificarPerfilSinConexionOSinSesion() = runTest {
        assertTrue(repo.actualizarPerfil("Camila", null, null) is ResultadoApi.Error) // sin login

        coEvery { api.login(any()) } returns Datos.usuarioDto(1, Rol.OPERARIO)
        repo.login("operario@cloro.cl", "Cloro123")
        coEvery { api.actualizarPerfil(any(), any(), any()) } throws IOException("sin red")
        assertEquals(ResultadoApi.SinConexion, repo.actualizarPerfil("Camila", null, null))
    }
}
