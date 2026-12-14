package cl.duoc.cloroenlinea.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoSincronizacion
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

data class AdminPuntosUiState(
    val puntos: List<PuntoResumen> = emptyList(),
    val puntoAEliminar: PuntoResumen? = null,
    val procesando: Boolean = false,
    val cargando: Boolean = true
)

/**
 * Lista de puntos para administrar (CRUD contra ms-monitoreo).
 * Leer: la lista viene de Room (que se sincroniza con GET /api/puntos).
 * Eliminar: DELETE /api/puntos/{codigo}. Crear y editar se hacen en FormularioPuntoScreen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminPuntosViewModel(
    private val authRepository: AuthRepository,
    private val medicionRepository: MedicionRepository
) : ViewModel() {

    private val puntoAEliminar = MutableStateFlow<PuntoResumen?>(null)
    private val procesando = MutableStateFlow(false)

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    val uiState: StateFlow<AdminPuntosUiState> = combine(
        authRepository.sesion.filterNotNull().flatMapLatest { medicionRepository.observarPuntos(it.granjaIds) },
        puntoAEliminar,
        procesando
    ) { puntos, eliminar, ocupado ->
        AdminPuntosUiState(puntos, eliminar, ocupado, cargando = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminPuntosUiState())

    /** Trae la lista actualizada de puntos desde ms-monitoreo. */
    fun refrescar() {
        val usuario = authRepository.sesion.value ?: return
        viewModelScope.launch {
            procesando.value = true
            val r = medicionRepository.sincronizar(usuario.granjaIds, solicitarLecturas = false)
            procesando.value = false
            when (r) {
                is ResultadoSincronizacion.Exito -> Unit
                ResultadoSincronizacion.SinConexion -> _mensajes.send("Sin conexión con ms-monitoreo")
                is ResultadoSincronizacion.Error -> _mensajes.send(r.mensaje)
            }
        }
    }

    fun pedirEliminar(punto: PuntoResumen) {
        puntoAEliminar.value = punto
    }

    fun cancelarEliminar() {
        puntoAEliminar.value = null
    }

    fun confirmarEliminar() {
        val punto = puntoAEliminar.value ?: return
        puntoAEliminar.value = null
        viewModelScope.launch {
            procesando.value = true
            val r = medicionRepository.eliminarPunto(punto.punto.codigo)
            procesando.value = false
            _mensajes.send(r.mensajeParaUsuario() ?: "Punto ${punto.punto.codigo} eliminado")
        }
    }
}
