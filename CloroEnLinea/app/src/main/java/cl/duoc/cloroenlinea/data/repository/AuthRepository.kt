package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.local.SesionManager
import cl.duoc.cloroenlinea.data.local.dao.UsuarioDao
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.domain.Seguridad
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface ResultadoLogin {
    data class Exito(val usuario: UsuarioSesion) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
}

/**
 * Repositorio de autenticación. Es la ÚNICA clase que sabe cómo se valida un usuario
 * y dónde se guarda la sesión. Los ViewModels solo leen "sesion".
 * El login es local (usuarios ficticios en Room) para poder entrar sin conexión.
 */
class AuthRepository(
    private val usuarioDao: UsuarioDao,
    private val sesionManager: SesionManager
) {
    private val _sesion = MutableStateFlow<UsuarioSesion?>(null)
    val sesion: StateFlow<UsuarioSesion?> = _sesion.asStateFlow()

    suspend fun login(email: String, password: String): ResultadoLogin {
        val correo = email.trim().lowercase()
        val usuario = usuarioDao.buscarPorEmail(correo)
        val hash = Seguridad.hashPassword(correo, password)
        if (usuario == null || usuario.passwordHash != hash) return ResultadoLogin.CredencialesInvalidas

        val sesion = usuario.aSesion()
        sesionManager.guardarUsuarioId(usuario.id)
        _sesion.value = sesion
        return ResultadoLogin.Exito(sesion)
    }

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

    private suspend fun UsuarioEntity.aSesion() = UsuarioSesion(
        id = id,
        nombre = nombre,
        email = email,
        rol = rol,
        granjaIds = usuarioDao.obtenerGranjasDeUsuario(id)
    )
}
