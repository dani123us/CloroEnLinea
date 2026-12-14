package cl.duoc.cloroenlinea.ui.screens.detalle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.Clima
import cl.duoc.cloroenlinea.data.repository.ClimaRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Períodos de consulta del historial (respuesta 27). */
enum class Periodo(val etiqueta: String, val millis: Long) {
    HORAS_24("24 h", 24 * 60 * 60 * 1000L),
    DIAS_7("7 días", 7 * 24 * 60 * 60 * 1000L),
    DIAS_30("30 días", 30 * 24 * 60 * 60 * 1000L)
}

data class Estadisticas(val promedio: Double, val minimo: Double, val maximo: Double, val total: Int)

/** Estado de la consulta a la API externa (Open-Meteo). */
sealed interface EstadoClima {
    data object Cargando : EstadoClima
    data class Disponible(val clima: Clima) : EstadoClima
    data class NoDisponible(val mensaje: String) : EstadoClima
}

data class DetallePuntoUiState(
    val punto: PuntoResumen? = null,
    val periodo: Periodo = Periodo.HORAS_24,
    val historial: List<MedicionEntity> = emptyList(),
    val puedeRegistrar: Boolean = false,
    val clima: EstadoClima = EstadoClima.Cargando,
    val cargando: Boolean = true
) {
    val estadisticas: Estadisticas?
        get() = if (historial.isEmpty()) null else Estadisticas(
            promedio = historial.map { it.valorPpm }.average(),
            minimo = historial.minOf { it.valorPpm },
            maximo = historial.maxOf { it.valorPpm },
            total = historial.size
        )

    /** Las 10 mediciones más recientes del período, de la más nueva a la más antigua. */
    val ultimas: List<MedicionEntity> get() = historial.takeLast(10).reversed()
}

@OptIn(ExperimentalCoroutinesApi::class)
class DetallePuntoViewModel(
    savedStateHandle: SavedStateHandle,
    private val medicionRepository: MedicionRepository,
    authRepository: AuthRepository,
    private val climaRepository: ClimaRepository
) : ViewModel() {

    /** El código del punto llega como argumento de la ruta "punto/{puntoCodigo}". */
    val puntoCodigo: String = checkNotNull(savedStateHandle[Rutas.ARG_PUNTO])

    private val periodo = MutableStateFlow(Periodo.HORAS_24)
    private val clima = MutableStateFlow<EstadoClima>(EstadoClima.Cargando)

    // Cada vez que cambia el período se cambia la consulta (flatMapLatest cancela la anterior)
    private val historial = periodo.flatMapLatest { p ->
        medicionRepository.observarHistorial(puntoCodigo, System.currentTimeMillis() - p.millis)
    }

    val uiState: StateFlow<DetallePuntoUiState> = combine(
        medicionRepository.observarPunto(puntoCodigo),
        periodo,
        historial,
        authRepository.sesion,
        clima
    ) { punto, p, mediciones, sesion, estadoClima ->
        DetallePuntoUiState(
            punto = punto,
            periodo = p,
            historial = mediciones,
            puedeRegistrar = sesion?.puedeRegistrarMediciones == true,
            clima = estadoClima,
            cargando = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetallePuntoUiState())

    init {
        cargarClima()
    }

    fun cambiarPeriodo(nuevo: Periodo) {
        periodo.value = nuevo
    }

    /** API EXTERNA: clima actual en las coordenadas del punto. */
    fun cargarClima() {
        viewModelScope.launch {
            clima.value = EstadoClima.Cargando
            val punto = medicionRepository.obtenerPunto(puntoCodigo)
            if (punto == null) {
                clima.value = EstadoClima.NoDisponible("Punto no encontrado")
                return@launch
            }
            clima.value = when (val r = climaRepository.obtenerClima(punto.latitud, punto.longitud)) {
                is ResultadoApi.Exito -> EstadoClima.Disponible(r.datos)
                else -> EstadoClima.NoDisponible(
                    if (r is ResultadoApi.SinConexion) "Sin conexión a internet" else r.mensajeParaUsuario() ?: "Error"
                )
            }
        }
    }
}
