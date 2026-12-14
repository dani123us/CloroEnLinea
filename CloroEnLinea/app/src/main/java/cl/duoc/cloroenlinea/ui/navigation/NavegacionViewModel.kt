package cl.duoc.cloroenlinea.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/** Datos que necesita la barra inferior: el usuario (para sus pestañas) y el contador de alertas. */
@OptIn(ExperimentalCoroutinesApi::class)
class NavegacionViewModel(
    authRepository: AuthRepository,
    alertaRepository: AlertaRepository
) : ViewModel() {

    val sesion: StateFlow<UsuarioSesion?> = authRepository.sesion

    val alertasAbiertas: StateFlow<Int> = authRepository.sesion
        .flatMapLatest { usuario ->
            if (usuario == null) flowOf(0) else alertaRepository.observarCantidadAbiertas(usuario.granjaIds)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
