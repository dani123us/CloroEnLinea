package cl.duoc.cloroenlinea.ui.screens.puntos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoSincronizacion
import cl.duoc.cloroenlinea.domain.Config
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PuntosUiState(
    val usuario: UsuarioSesion? = null,
    val puntos: List<PuntoResumen> = emptyList(),
    val granjas: List<GranjaEntity> = emptyList(),
    val filtroGranja: String? = null,
    val sincronizando: Boolean = false,
    val pendientes: Int = 0,
    val cargando: Boolean = true
) {
    /** Estado derivado: se calcula a partir de los datos, no se guarda aparte. */
    val puntosFiltrados: List<PuntoResumen>
        get() = if (filtroGranja == null) puntos else puntos.filter { it.punto.granjaId == filtroGranja }

    fun cantidad(estado: EstadoCloro): Int = puntosFiltrados.count { it.ultimoEstado == estado }

    val puedeAdministrar: Boolean get() = usuario?.puedeAdministrarPuntos == true
}

/**
 * Lista de puntos con su estado actual.
 * uiState se arma COMBINANDO varios flujos: los datos de Room y el estado propio de la pantalla
 * (filtro y sincronización). Cuando cualquiera cambia, se emite un nuevo PuntosUiState.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PuntosViewModel(
    private val authRepository: AuthRepository,
    private val medicionRepository: MedicionRepository
) : ViewModel() {

    private val filtroGranja = MutableStateFlow<String?>(null)
    private val sincronizando = MutableStateFlow(false)

    // Mensajes de una sola vez (Snackbar). Un Channel evita que se repitan al girar la pantalla.
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    val uiState: StateFlow<PuntosUiState> = authRepository.sesion
        .filterNotNull()
        .flatMapLatest { usuario ->
            combine(
                medicionRepository.observarPuntos(usuario.granjaIds),
                medicionRepository.observarGranjas(usuario.granjaIds),
                filtroGranja,
                sincronizando,
                medicionRepository.observarPendientes()
            ) { puntos, granjas, filtro, sync, pendientes ->
                PuntosUiState(usuario, puntos, granjas, filtro, sync, pendientes, cargando = false)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PuntosUiState())

    init {
        // Al abrir: descarga lo nuevo desde los microservicios (sin generar lecturas).
        sincronizar(automatico = true, solicitarLecturas = false, avisarErrores = true)
        // Luego, cada 5 minutos pide lecturas nuevas al sistema de monitoreo (respuesta 10).
        viewModelScope.launch {
            while (isActive) {
                delay(Config.INTERVALO_SINCRONIZACION_MS)
                sincronizar(automatico = true)
            }
        }
    }

    fun seleccionarGranja(granjaId: String?) {
        filtroGranja.value = granjaId
    }

    fun sincronizar(
        automatico: Boolean = false,
        solicitarLecturas: Boolean = true,
        avisarErrores: Boolean = !automatico
    ) {
        if (sincronizando.value) return
        val usuario = authRepository.sesion.value ?: return
        viewModelScope.launch {
            sincronizando.value = true
            val resultado = medicionRepository.sincronizar(usuario.granjaIds, solicitarLecturas)
            sincronizando.value = false

            val mensaje = when (resultado) {
                is ResultadoSincronizacion.Exito -> when {
                    resultado.alertasNuevas > 0 -> "${resultado.alertasNuevas} alerta(s) nueva(s) detectada(s)"
                    automatico -> null
                    resultado.enviadas > 0 -> "Datos actualizados · ${resultado.enviadas} medición(es) pendiente(s) enviada(s)"
                    else -> "Datos actualizados (${resultado.recibidas} lecturas nuevas)"
                }
                ResultadoSincronizacion.SinConexion ->
                    if (avisarErrores) "Sin conexión con los microservicios: se muestran los últimos datos guardados" else null
                is ResultadoSincronizacion.Error ->
                    if (avisarErrores) "Error al sincronizar: ${resultado.mensaje}" else null
            }
            mensaje?.let { _mensajes.send(it) }
        }
    }
}
