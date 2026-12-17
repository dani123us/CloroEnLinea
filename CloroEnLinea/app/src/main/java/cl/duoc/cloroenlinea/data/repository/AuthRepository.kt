package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.SesionManager
import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.local.dao.UsuarioDao
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.UsuariosApiService
import cl.duoc.cloroenlinea.data.remote.dto.CambioPerfilRequest
import cl.duoc.cloroenlinea.data.remote.dto.LoginRequest
import cl.duoc.cloroenlinea.data.remote.dto.RecuperarRequest
import cl.duoc.cloroenlinea.data.remote.dto.RegistroRequest
import cl.duoc.cloroenlinea.data.remote.dto.UsuarioDto
import cl.duoc.cloroenlinea.data.remote.llamarApi
import cl.duoc.cloroenlinea.data.remote.llamarApiSinCuerpo
import cl.duoc.cloroenlinea.domain.Seguridad
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface ResultadoLogin {
    /** sinConexion = true cuando se validó contra la copia local porque ms-usuarios no respondió. */
    data class Exito(val usuario: UsuarioSesion, val sinConexion: Boolean = false) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
    /** El servidor rechazó el ingreso por otro motivo (ej: cuenta desactivada). */
    data class Rechazado(val mensaje: String) : ResultadoLogin
}

/**
 * Repositorio de autenticación. Es la ÚNICA clase que sabe cómo se valida un usuario
 * y dónde se guarda la sesión. Los ViewModels solo leen "sesion".
 *
 * Almacenamiento EXTERNO vs LOCAL:
 *  - ms-usuarios (externo) es la fuente oficial: login, registro y recuperación de contraseña.
 *  - Room (local) guarda una copia de cada usuario que ingresó, para poder entrar sin conexión.
 */
class AuthRepository(
    private val usuarioDao: UsuarioDao,
    private val granjaDao: GranjaDao,
    private val sesionManager: SesionManager,
    private val api: UsuariosApiService
) {
    private val _sesion = MutableStateFlow<UsuarioSesion?>(null)
    val sesion: StateFlow<UsuarioSesion?> = _sesion.asStateFlow()

    suspend fun login(email: String, password: String): ResultadoLogin {
        val correo = normalizar(email)
        return when (val r = llamarApi { api.login(LoginRequest(correo, password)) }) {
            is ResultadoApi.Exito -> {
                guardarCopiaLocal(r.datos, Seguridad.hashPassword(correo, password))
                ResultadoLogin.Exito(iniciarSesion(r.datos.id))
            }
            is ResultadoApi.Error ->
                if (r.codigo == 401) ResultadoLogin.CredencialesInvalidas else ResultadoLogin.Rechazado(r.mensaje)
            ResultadoApi.SinConexion -> loginLocal(correo, password)
        }
    }

    /** Respaldo sin conexión: se compara el hash con la copia guardada en Room. */
    private suspend fun loginLocal(correo: String, password: String): ResultadoLogin {
        val usuario = usuarioDao.buscarPorEmail(correo)
        if (usuario == null || usuario.passwordHash != Seguridad.hashPassword(correo, password)) {
            return ResultadoLogin.CredencialesInvalidas
        }
        return ResultadoLogin.Exito(iniciarSesion(usuario.id), sinConexion = true)
    }

    // ---------- Registro y recuperación (requieren conexión con ms-usuarios) ----------

    /** Las granjas que puede elegir un usuario nuevo (vienen de la base local). */
    suspend fun granjasDisponibles(): List<GranjaEntity> = granjaDao.obtenerGranjas()

    suspend fun registrar(
        nombre: String, email: String, password: String, granjaId: String, pregunta: String, respuesta: String
    ): ResultadoApi<UsuarioDto> {
        val correo = normalizar(email)
        val r = llamarApi {
            api.registrar(RegistroRequest(nombre.trim(), correo, password, granjaId, pregunta, respuesta.trim()))
        }
        if (r is ResultadoApi.Exito) guardarCopiaLocal(r.datos, Seguridad.hashPassword(correo, password))
        return r
    }

    suspend fun obtenerPregunta(email: String): ResultadoApi<String> =
        when (val r = llamarApi { api.pregunta(normalizar(email)) }) {
            is ResultadoApi.Exito -> ResultadoApi.Exito(r.datos.pregunta)
            is ResultadoApi.Error -> r
            ResultadoApi.SinConexion -> ResultadoApi.SinConexion
        }

    suspend fun recuperarPassword(email: String, respuesta: String, nuevaPassword: String): ResultadoApi<Unit> {
        val correo = normalizar(email)
        val r = llamarApiSinCuerpo { api.recuperar(RecuperarRequest(correo, respuesta.trim(), nuevaPassword)) }
        // La copia local también se actualiza, para que la nueva contraseña sirva sin conexión
        if (r is ResultadoApi.Exito) usuarioDao.actualizarPassword(correo, Seguridad.hashPassword(correo, nuevaPassword))
        return r
    }

    // ---------- Modificación de perfil (requiere conexión con ms-usuarios) ----------

    /**
     * Cambia el nombre y, si viene passwordNueva, también la contraseña.
     * Primero se guarda en ms-usuarios (fuente oficial) y después en la copia local y la sesión.
     */
    suspend fun actualizarPerfil(nombre: String, passwordActual: String?, passwordNueva: String?): ResultadoApi<UsuarioSesion> {
        val actual = _sesion.value ?: return ResultadoApi.Error(401, "No hay una sesión activa")
        val cambiaPassword = !passwordNueva.isNullOrEmpty()
        val r = llamarApi {
            api.actualizarPerfil(
                actual.id, actual.id,
                CambioPerfilRequest(nombre.trim(), passwordActual.takeIf { cambiaPassword }, passwordNueva.takeIf { cambiaPassword })
            )
        }
        return when (r) {
            is ResultadoApi.Exito -> {
                val local = usuarioDao.obtenerPorId(actual.id)
                val hash = if (cambiaPassword) Seguridad.hashPassword(actual.email, passwordNueva!!) else local?.passwordHash.orEmpty()
                guardarCopiaLocal(r.datos, hash)
                val sesion = checkNotNull(usuarioDao.obtenerPorId(actual.id)).aSesion()
                _sesion.value = sesion
                ResultadoApi.Exito(sesion)
            }
            is ResultadoApi.Error -> r
            ResultadoApi.SinConexion -> ResultadoApi.SinConexion
        }
    }

    // ---------- Sesión ----------

    /** Al abrir la app: si hay un id guardado en DataStore, se recupera el usuario. */
    suspend fun restaurarSesion(): Boolean {
        if (_sesion.value != null) return true
        val id = sesionManager.obtenerUsuarioId() ?: return false
        val usuario = usuarioDao.obtenerPorId(id) ?: return false
        _sesion.value = usuario.aSesion()
        return true
    }

    suspend fun logout() {
        sesionManager.cerrarSesion()
        _sesion.value = null
    }

    private suspend fun iniciarSesion(id: Long): UsuarioSesion {
        val sesion = checkNotNull(usuarioDao.obtenerPorId(id)).aSesion()
        sesionManager.guardarUsuarioId(id)
        _sesion.value = sesion
        return sesion
    }

    private suspend fun guardarCopiaLocal(dto: UsuarioDto, hash: String) {
        val granjasLocales = granjaDao.obtenerIdsGranjas().toSet()
        usuarioDao.guardarUsuario(
            UsuarioEntity(dto.id, dto.nombre, dto.email, hash, dto.rol),
            dto.granjaIds.filter { it in granjasLocales } // evita romper la clave foránea
        )
    }

    private suspend fun UsuarioEntity.aSesion() = UsuarioSesion(
        id = id,
        nombre = nombre,
        email = email,
        rol = rol,
        granjaIds = usuarioDao.obtenerGranjasDeUsuario(id)
    )

    private fun normalizar(email: String) = email.trim().lowercase()
}
