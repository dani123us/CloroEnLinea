package cl.duoc.cloroenlinea.ui.screens.alertas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.consulta.AlertaConPunto
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlertasUiState(
    val alertas: List<AlertaConPunto> = emptyList(),
    val pestana: EstadoAlerta = EstadoAlerta.ABIERTA,
    val ahora: Long = System.currentTimeMillis(),
    val actualizando: Boolean = false,
    val cargando: Boolean = true
) {
    val abiertas: List<AlertaConPunto> get() = alertas.filter { it.alerta.estado == EstadoAlerta.ABIERTA }
    val cerradas: List<AlertaConPunto> get() = alertas.filter { it.alerta.estado == EstadoAlerta.CERRADA }
    val visibles: List<AlertaConPunto> get() = if (pestana == EstadoAlerta.ABIERTA) abiertas else cerradas
}

/** Historial de alertas abiertas y cerradas (respuesta 24) con su antigüedad (respuesta 25). */
@OptIn(ExperimentalCoroutinesApi::class)
class AlertasViewModel(
    private val authRepository: AuthRepository,
    private val alertaRepository: AlertaRepository
) : ViewModel() {

    private val pestana = MutableStateFlow(EstadoAlerta.ABIERTA)
    private val actualizando = MutableStateFlow(false)

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    /** "Reloj" que emite cada 30 s para que la antigüedad ("hace 12 min") se mantenga al día. */
    private val reloj = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000)
        }
    }

    val uiState: StateFlow<AlertasUiState> = combine(
        authRepository.sesion.filterNotNull().flatMapLatest { alertaRepository.observarAlertas(it.granjaIds) },
        pestana,
        reloj,
        actualizando
    ) { alertas, p, ahora, cargandoRemoto ->
        AlertasUiState(alertas, p, ahora, cargandoRemoto, cargando = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlertasUiState())

    init {
        actualizar()
    }

    fun cambiarPestana(nueva: EstadoAlerta) {
        pestana.value = nueva
    }

    /** Descarga las alertas desde ms-alertas (deslizar hacia abajo). */
    fun actualizar() {
        val usuario = authRepository.sesion.value ?: return
        viewModelScope.launch {
            actualizando.value = true
            val r = alertaRepository.actualizarAlertas(usuario.granjaIds)
            actualizando.value = false
            r.mensajeParaUsuario()?.let { _mensajes.send(it) }
        }
    }
}
