package cl.duoc.cloroenlinea.ui.screens.cuenta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroUiState(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val granjas: List<GranjaEntity> = emptyList(),
    val granja: GranjaEntity? = null,
    val pregunta: String? = null,
    val respuesta: String = "",
    val nombreError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmacionError: String? = null,
    val granjaError: String? = null,
    val preguntaError: String? = null,
    val respuestaError: String? = null,
    val mostrarPassword: Boolean = false,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    val intentosFallidos: Int = 0,
    val registrado: Boolean = false
) {
    val hayErrores: Boolean
        get() = listOf(nombreError, emailError, passwordError, confirmacionError, granjaError, preguntaError, respuestaError)
            .any { it != null }
}

/**
 * Registro de usuario. Toda cuenta nueva queda con rol OPERARIO (lo decide ms-usuarios):
 * solo el administrador puede darle más privilegios.
 */
class RegistroViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val granjas = authRepository.granjasDisponibles()
            _uiState.update { it.copy(granjas = granjas) }
        }
    }

    fun onNombre(v: String) = _uiState.update { it.copy(nombre = v, nombreError = null, errorGeneral = null) }
    fun onEmail(v: String) = _uiState.update { it.copy(email = v, emailError = null, errorGeneral = null) }
    fun onPassword(v: String) = _uiState.update { it.copy(password = v, passwordError = null) }
    fun onConfirmacion(v: String) = _uiState.update { it.copy(confirmacion = v, confirmacionError = null) }
    fun onGranja(g: GranjaEntity) = _uiState.update { it.copy(granja = g, granjaError = null) }
    fun onPregunta(p: String) = _uiState.update { it.copy(pregunta = p, preguntaError = null) }
    fun onRespuesta(v: String) = _uiState.update { it.copy(respuesta = v, respuestaError = null) }
    fun alternarMostrarPassword() = _uiState.update { it.copy(mostrarPassword = !it.mostrarPassword) }

    fun registrar() {
        val e = _uiState.value
        val validado = e.copy(
            nombreError = Validadores.validarNombre(e.nombre),
            emailError = Validadores.validarEmail(e.email),
            passwordError = Validadores.validarPasswordNueva(e.password),
            confirmacionError = Validadores.validarConfirmacion(e.password, e.confirmacion),
            granjaError = Validadores.validarSeleccion(e.granja, "una granja"),
            preguntaError = Validadores.validarSeleccion(e.pregunta, "una pregunta de seguridad"),
            respuestaError = Validadores.validarRespuestaSeguridad(e.respuesta),
            errorGeneral = null
        )
        if (validado.hayErrores) {
            _uiState.value = validado.copy(intentosFallidos = e.intentosFallidos + 1)
            return
        }
        _uiState.value = validado.copy(guardando = true)
        viewModelScope.launch {
            val r = authRepository.registrar(e.nombre, e.email, e.password, e.granja!!.id, e.pregunta!!, e.respuesta)
            _uiState.update {
                when (r) {
                    is ResultadoApi.Exito -> it.copy(guardando = false, registrado = true)
                    else -> it.copy(guardando = false, errorGeneral = r.mensajeParaUsuario(), intentosFallidos = it.intentosFallidos + 1)
                }
            }
        }
    }

    companion object {
        val PREGUNTAS = listOf(
            "¿Cómo se llamaba tu primera mascota?",
            "¿En qué ciudad naciste?",
            "¿Cuál es tu comida favorita?",
            "¿Cómo se llamaba tu escuela básica?"
        )
    }
}
