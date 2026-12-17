package cl.duoc.cloroenlinea.ui.screens.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoSincronizacion
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val usuario: UsuarioSesion? = null,
    val granjas: List<GranjaEntity> = emptyList(),
    val pendientes: Int = 0,
    val sincronizando: Boolean = false,
    val sesionCerrada: Boolean = false
)

/**
 * Estado del formulario "Editar perfil".
 * Los campos de contraseña son opcionales: si se dejan vacíos, solo se cambia el nombre.
 */
data class FormularioPerfil(
    val abierto: Boolean = false,
    val nombre: String = "",
    val passwordActual: String = "",
    val passwordNueva: String = "",
    val confirmacion: String = "",
    val mostrarPassword: Boolean = false,
    val errorNombre: String? = null,
    val errorPasswordActual: String? = null,
    val errorPasswordNueva: String? = null,
    val errorConfirmacion: String? = null,
    val guardando: Boolean = false
) {
    val cambiaPassword: Boolean get() = passwordActual.isNotEmpty() || passwordNueva.isNotEmpty() || confirmacion.isNotEmpty()
}

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModel(
    private val authRepository: AuthRepository,
    private val medicionRepository: MedicionRepository
) : ViewModel() {

    private val sincronizando = MutableStateFlow(false)
    private val sesionCerrada = MutableStateFlow(false)
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    val uiState: StateFlow<PerfilUiState> = combine(
        authRepository.sesion.filterNotNull().flatMapLatest { u ->
            combine(medicionRepository.observarGranjas(u.granjaIds), medicionRepository.observarPendientes()) { g, p -> Triple(u, g, p) }
        },
        sincronizando,
        sesionCerrada
    ) { (usuario, granjas, pendientes), sync, cerrada ->
        PerfilUiState(usuario, granjas, pendientes, sync, cerrada)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerfilUiState())

    private val _formulario = MutableStateFlow(FormularioPerfil())
    val formulario: StateFlow<FormularioPerfil> = _formulario.asStateFlow()

    // ---------- Modificación de perfil ----------

    fun abrirEdicion() {
        val usuario = authRepository.sesion.value ?: return
        _formulario.value = FormularioPerfil(abierto = true, nombre = usuario.nombre)
    }

    fun cerrarEdicion() {
        _formulario.value = FormularioPerfil()
    }

    fun onNombreChange(valor: String) = _formulario.update { it.copy(nombre = valor.take(Validadores.MAX_NOMBRE), errorNombre = null) }
    fun onPasswordActualChange(valor: String) = _formulario.update { it.copy(passwordActual = valor, errorPasswordActual = null) }
    fun onPasswordNuevaChange(valor: String) = _formulario.update { it.copy(passwordNueva = valor, errorPasswordNueva = null) }
    fun onConfirmacionChange(valor: String) = _formulario.update { it.copy(confirmacion = valor, errorConfirmacion = null) }
    fun alternarPassword() = _formulario.update { it.copy(mostrarPassword = !it.mostrarPassword) }

    fun guardarPerfil() {
        val f = _formulario.value
        if (f.guardando) return
        val conErrores = f.copy(
            errorNombre = Validadores.validarNombre(f.nombre),
            errorPasswordActual = if (f.cambiaPassword) Validadores.validarPassword(f.passwordActual) else null,
            errorPasswordNueva = if (f.cambiaPassword) Validadores.validarCambioPassword(f.passwordActual, f.passwordNueva) else null,
            errorConfirmacion = if (f.cambiaPassword) Validadores.validarConfirmacion(f.passwordNueva, f.confirmacion) else null
        )
        if (listOf(conErrores.errorNombre, conErrores.errorPasswordActual, conErrores.errorPasswordNueva, conErrores.errorConfirmacion).any { it != null }) {
            _formulario.value = conErrores
            return
        }

        viewModelScope.launch {
            _formulario.update { it.copy(guardando = true) }
            val r = authRepository.actualizarPerfil(
                nombre = f.nombre,
                passwordActual = f.passwordActual.takeIf { f.cambiaPassword },
                passwordNueva = f.passwordNueva.takeIf { f.cambiaPassword }
            )
            when (r) {
                is ResultadoApi.Exito -> {
                    _formulario.value = FormularioPerfil()
                    _mensajes.send(if (f.cambiaPassword) "Perfil y contraseña actualizados" else "Perfil actualizado")
                }
                is ResultadoApi.Error ->
                    // El servidor avisa si la contraseña actual no es correcta: se muestra en ese campo
                    if (r.mensaje.contains("contraseña actual", ignoreCase = true)) {
                        _formulario.update { it.copy(guardando = false, errorPasswordActual = r.mensaje) }
                    } else {
                        _formulario.update { it.copy(guardando = false) }
                        _mensajes.send("Error: ${r.mensaje}")
                    }
                ResultadoApi.SinConexion -> {
                    _formulario.update { it.copy(guardando = false) }
                    _mensajes.send("Sin conexión. Para modificar tu perfil necesitas internet.")
                }
            }
        }
    }

    // ---------- Sincronización y sesión ----------

    fun sincronizar() {
        val usuario = authRepository.sesion.value ?: return
        viewModelScope.launch {
            sincronizando.value = true
            val r = medicionRepository.sincronizar(usuario.granjaIds, solicitarLecturas = false)
            sincronizando.value = false
            _mensajes.send(
                when (r) {
                    is ResultadoSincronizacion.Exito -> "Sincronizado: ${r.enviadas} medición(es) enviada(s)"
                    ResultadoSincronizacion.SinConexion -> "Sin conexión. Las mediciones siguen guardadas en el teléfono."
                    is ResultadoSincronizacion.Error -> "Error: ${r.mensaje}"
                }
            )
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            authRepository.logout()
            sesionCerrada.value = true
        }
    }
}
