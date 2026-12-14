package cl.duoc.cloroenlinea.ui.screens.resumen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.consulta.AlertaConPunto
import cl.duoc.cloroenlinea.data.local.consulta.EstadisticaPunto
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.ui.screens.detalle.Periodo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class ResumenGranja(val nombre: String, val promedio: Double, val minimo: Double, val maximo: Double, val lecturas: Int)

data class ResumenUiState(
    val puntos: List<PuntoResumen> = emptyList(),
    val estadisticas: List<EstadisticaPunto> = emptyList(),
    val alertas: List<AlertaConPunto> = emptyList(),
    val periodo: Periodo = Periodo.DIAS_7,
    val cargando: Boolean = true
) {
    val totalPuntos: Int get() = puntos.size
    fun cantidad(estado: EstadoCloro): Int = puntos.count { it.ultimoEstado == estado }
    val porcentajeNormal: Int get() = if (puntos.isEmpty()) 0 else cantidad(EstadoCloro.NORMAL) * 100 / puntos.size

    private val abiertas get() = alertas.filter { it.alerta.estado == EstadoAlerta.ABIERTA }
    val criticasAbiertas: Int get() = abiertas.count { it.alerta.gravedad == EstadoCloro.CRITICO }
    val advertenciasAbiertas: Int get() = abiertas.count { it.alerta.gravedad == EstadoCloro.ADVERTENCIA }

    /** Promedio ponderado por cantidad de lecturas de cada punto. */
    val promedioGeneral: Double?
        get() {
            val total = estadisticas.sumOf { it.total }
            return if (total == 0) null else estadisticas.sumOf { it.promedio * it.total } / total
        }

    val porGranja: List<ResumenGranja>
        get() = estadisticas.groupBy { it.granjaNombre }.map { (nombre, lista) ->
            val total = lista.sumOf { it.total }
            ResumenGranja(
                nombre = nombre,
                promedio = lista.sumOf { it.promedio * it.total } / total,
                minimo = lista.minOf { it.minimo },
                maximo = lista.maxOf { it.maximo },
                lecturas = total
            )
        }
}

/** Panel de la jefatura (respuesta 28): indicadores, promedios, mínimos/máximos y comparación entre puntos. */
@OptIn(ExperimentalCoroutinesApi::class)
class ResumenViewModel(
    authRepository: AuthRepository,
    medicionRepository: MedicionRepository,
    alertaRepository: AlertaRepository
) : ViewModel() {

    private val periodo = MutableStateFlow(Periodo.DIAS_7)

    val uiState: StateFlow<ResumenUiState> = authRepository.sesion.filterNotNull()
        .flatMapLatest { usuario ->
            combine(
                medicionRepository.observarPuntos(usuario.granjaIds),
                periodo.flatMapLatest { p ->
                    medicionRepository.observarEstadisticas(usuario.granjaIds, System.currentTimeMillis() - p.millis)
                },
                alertaRepository.observarAlertas(usuario.granjaIds),
                periodo
            ) { puntos, estadisticas, alertas, p ->
                ResumenUiState(puntos, estadisticas, alertas, p, cargando = false)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResumenUiState())

    fun cambiarPeriodo(nuevo: Periodo) {
        periodo.value = nuevo
    }
}
