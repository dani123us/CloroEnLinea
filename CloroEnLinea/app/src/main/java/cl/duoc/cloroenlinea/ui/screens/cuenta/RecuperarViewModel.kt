package cl.duoc.cloroenlinea.ui.screens.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** La recuperación tiene 3 pasos: escribir el correo, responder la pregunta, y listo. */
enum class PasoRecuperacion { CORREO, RESPUESTA, LISTO }

data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val email: String = "",
    val pregunta: String = "",
    val respuesta: String = "",
    val nuevaPassword: String = "",
    val confirmacion: String = "",
    val emailError: String? = null,
    val respuestaError: String? = null,
    val passwordError: String? = null,
    val confirmacionError: String? = null,
    val mostrarPassword: Boolean = false,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val intentosFallidos: Int = 0
)

/**
 * Recuperación de contraseña con pregunta de seguridad (todo se verifica en ms-usuarios):
 *  1. Se busca la pregunta del correo (GET /api/auth/pregunta).
 *  2. Se envía la respuesta + la nueva contraseña (POST /api/auth/recuperar).
 */
class RecuperarViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarUiState())
    val uiState: StateFlow<RecuperarUiState> = _uiState.asStateFlow()

    fun onEmail(v: String) = _uiState.update { it.copy(email = v, emailError = null, errorGeneral = null) }
    fun onRespuesta(v: String) = _uiState.update { it.copy(respuesta = v, respuestaError = null, errorGeneral = null) }
    fun onNuevaPassword(v: String) = _uiState.update { it.copy(nuevaPassword = v, passwordError = null) }
    fun onConfirmacion(v: String) = _uiState.update { it.copy(confirmacion = v, confirmacionError = null) }
    fun alternarMostrarPassword() = _uiState.update { it.copy(mostrarPassword = !it.mostrarPassword) }

    /** Paso 1: buscar la pregunta de seguridad del correo. */
    fun buscarPregunta() {
        val error = Validadores.validarEmail(_uiState.value.email)
        if (error != null) {
            _uiState.update { it.copy(emailError = error, intentosFallidos = it.intentosFallidos + 1) }
            return
        }
        _uiState.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            val r = authRepository.obtenerPregunta(_uiState.value.email)
            _uiState.update {
                when (r) {
                    is ResultadoApi.Exito -> it.copy(cargando = false, pregunta = r.datos, paso = PasoRecuperacion.RESPUESTA)
                    else -> it.copy(cargando = false, errorGeneral = r.mensajeParaUsuario(), intentosFallidos = it.intentosFallidos + 1)
                }
            }
        }
    }

    /** Paso 2: responder y elegir la nueva contraseña. */
    fun cambiarPassword() {
        val e = _uiState.value
        val respuestaError = Validadores.validarRespuestaSeguridad(e.respuesta)
        val passwordError = Validadores.validarPasswordNueva(e.nuevaPassword)
        val confirmacionError = Validadores.validarConfirmacion(e.nuevaPassword, e.confirmacion)
        if (respuestaError != null || passwordError != null || confirmacionError != null) {
            _uiState.update {
                it.copy(
                    respuestaError = respuestaError, passwordError = passwordError,
                    confirmacionError = confirmacionError, intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }
        _uiState.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            val r = authRepository.recuperarPassword(e.email, e.respuesta, e.nuevaPassword)
            _uiState.update {
                when (r) {
                    is ResultadoApi.Exito -> it.copy(cargando = false, paso = PasoRecuperacion.LISTO)
                    else -> it.copy(cargando = false, errorGeneral = r.mensajeParaUsuario(), intentosFallidos = it.intentosFallidos + 1)
                }
            }
        }
    }

    /** Volver al paso 1 para escribir otro correo. */
    fun cambiarCorreo() = _uiState.update {
        RecuperarUiState(email = it.email)
    }
}
