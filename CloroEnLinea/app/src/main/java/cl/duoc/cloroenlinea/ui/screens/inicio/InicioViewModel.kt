package cl.duoc.cloroenlinea.ui.screens.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.DatosIniciales
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Pantalla de carga: prepara la base de datos (primera vez) y decide a dónde ir:
 * si hay sesión guardada → Puntos; si no → Login.
 */
class InicioViewModel(
    private val datosIniciales: DatosIniciales,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _destino = MutableStateFlow<String?>(null)
    val destino: StateFlow<String?> = _destino.asStateFlow()

    init {
        viewModelScope.launch {
            datosIniciales.cargarSiEsNecesario()
            val haySesion = authRepository.restaurarSesion()
            delay(TIEMPO_MINIMO_MS) // para que se vea la animación de bienvenida
            _destino.value = if (haySesion) Rutas.PUNTOS else Rutas.LOGIN
        }
    }

    companion object {
        const val TIEMPO_MINIMO_MS = 1200L
    }
}
