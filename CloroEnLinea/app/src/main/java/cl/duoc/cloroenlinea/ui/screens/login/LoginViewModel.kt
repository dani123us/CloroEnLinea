package cl.duoc.cloroenlinea.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoLogin
import cl.duoc.cloroenlinea.domain.Config
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Todo lo que la pantalla de login necesita mostrar, en un solo objeto inmutable. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val mostrarPassword: Boolean = false,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val intentosFallidos: Int = 0,      // dispara la animación de "sacudir"
    val validarEnVivo: Boolean = false, // tras el primer intento, se valida al escribir
    val loginExitoso: Boolean = false
)

/**
 * ViewModel del login (MVVM):
 *  - La pantalla llama a funciones (onEmailChange, iniciarSesion...).
 *  - El ViewModel valida con Validadores y actualiza el StateFlow.
 *  - La pantalla se redibuja sola al cambiar el estado.
 */
class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(valor: String) = _uiState.update {
        it.copy(
            email = valor,
            emailError = if (it.validarEnVivo) Validadores.validarEmail(valor) else null,
            errorGeneral = null
        )
    }

    fun onPasswordChange(valor: String) = _uiState.update {
        it.copy(
            password = valor,
            passwordError = if (it.validarEnVivo) Validadores.validarPassword(valor) else null,
            errorGeneral = null
        )
    }

    fun alternarMostrarPassword() = _uiState.update { it.copy(mostrarPassword = !it.mostrarPassword) }

    /** Atajo para la demostración: completa el formulario con un usuario de prueba. */
    fun usarCuentaDemo(email: String) = _uiState.update {
        it.copy(email = email, password = Config.PASSWORD_DEMO, emailError = null, passwordError = null, errorGeneral = null)
    }

    private fun mostrarError(mensaje: String) = _uiState.update {
        it.copy(cargando = false, errorGeneral = mensaje, intentosFallidos = it.intentosFallidos + 1)
    }

    fun iniciarSesion() {
        val estado = _uiState.value
        val errorEmail = Validadores.validarEmail(estado.email)
        val errorPassword = Validadores.validarPassword(estado.password)

        if (errorEmail != null || errorPassword != null) {
            _uiState.update {
                it.copy(
                    emailError = errorEmail,
                    passwordError = errorPassword,
                    validarEnVivo = true,
                    intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, errorGeneral = null) }
            when (val r = authRepository.login(estado.email, estado.password)) {
                is ResultadoLogin.Exito -> _uiState.update { it.copy(cargando = false, loginExitoso = true) }
                ResultadoLogin.CredencialesInvalidas -> mostrarError("Correo o contraseña incorrectos")
                is ResultadoLogin.Rechazado -> mostrarError(r.mensaje) // ej: cuenta desactivada
            }
        }
    }
}
