package cl.duoc.cloroenlinea.ui.screens.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoSincronizacion
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PerfilUiState(
    val usuario: UsuarioSesion? = null,
    val granjas: List<GranjaEntity> = emptyList(),
    val pendientes: Int = 0,
    val sincronizando: Boolean = false,
    val sesionCerrada: Boolean = false
)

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
