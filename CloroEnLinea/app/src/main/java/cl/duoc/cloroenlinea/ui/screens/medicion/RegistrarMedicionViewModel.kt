package cl.duoc.cloroenlinea.ui.screens.medicion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import cl.duoc.cloroenlinea.nativo.ResultadoUbicacion
import cl.duoc.cloroenlinea.nativo.UbicacionHelper
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Resultado que se muestra al guardar con éxito. */
data class MedicionGuardada(
    val valorPpm: Double,
    val estado: EstadoCloro,
    val tipo: TipoDesviacion?,
    val enviada: Boolean   // true: llegó a ms-monitoreo · false: quedó pendiente en el teléfono
) {
    val generaAlerta: Boolean get() = tipo != null
}

data class RegistrarMedicionUiState(
    val puntos: List<PuntoMedicionEntity> = emptyList(),
    val puntoCodigo: String? = null,
    val valorTexto: String = "",
    val observacion: String = "",
    // errores por campo (null = válido)
    val puntoError: String? = null,
    val valorError: String? = null,
    val observacionError: String? = null,
    // GPS
    val latitud: Double? = null,
    val longitud: Double? = null,
    val precisionMetros: Float? = null,
    val distanciaAlPuntoMetros: Float? = null,
    val buscandoUbicacion: Boolean = false,
    val mensajeUbicacion: String? = null,
    // envío
    val guardando: Boolean = false,
    val intentosFallidos: Int = 0,
    val validarEnVivo: Boolean = false,
    val guardada: MedicionGuardada? = null
) {
    val puntoSeleccionado: PuntoMedicionEntity? get() = puntos.firstOrNull { it.codigo == puntoCodigo }

    /** Vista previa: con qué estado quedaría el valor que se está escribiendo. */
    val estadoPrevisto: EstadoCloro?
        get() = if (Validadores.validarNivelCloro(valorTexto) != null) null
        else Validadores.parsearDecimal(valorTexto)?.let { ReglasCloro.evaluar(it) }

    val tipoPrevisto: TipoDesviacion?
        get() = if (estadoPrevisto == null) null else Validadores.parsearDecimal(valorTexto)?.let { ReglasCloro.tipoDesviacion(it) }

    val tieneUbicacion: Boolean get() = latitud != null && longitud != null
}

/**
 * Formulario de registro manual de una medición (operario en terreno).
 * Campos: punto (obligatorio), nivel de cloro (obligatorio, 0–10, 2 decimales),
 * observación (opcional, máx. 200) y ubicación GPS (opcional).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistrarMedicionViewModel(
    savedStateHandle: SavedStateHandle,
    private val medicionRepository: MedicionRepository,
    private val authRepository: AuthRepository,
    private val ubicacionHelper: UbicacionHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RegistrarMedicionUiState(puntoCodigo = savedStateHandle.get<String>(Rutas.ARG_PUNTO))
    )
    val uiState: StateFlow<RegistrarMedicionUiState> = _uiState.asStateFlow()

    init {
        // Carga los puntos de las granjas asignadas al usuario para la lista desplegable
        viewModelScope.launch {
            authRepository.sesion.filterNotNull()
                .flatMapLatest { medicionRepository.observarPuntosDisponibles(it.granjaIds) }
                .collect { puntos -> _uiState.update { it.copy(puntos = puntos) } }
        }
    }

    fun onPuntoSeleccionado(punto: PuntoMedicionEntity) = _uiState.update {
        it.copy(
            puntoCodigo = punto.codigo,
            puntoError = null,
            distanciaAlPuntoMetros = calcularDistancia(it.latitud, it.longitud, punto)
        )
    }

    fun onValorChange(texto: String) {
        val limpio = Validadores.filtrarDecimal(texto)
        _uiState.update {
            it.copy(valorTexto = limpio, valorError = if (it.validarEnVivo) Validadores.validarNivelCloro(limpio) else null)
        }
    }

    fun onObservacionChange(texto: String) = _uiState.update {
        it.copy(observacion = texto, observacionError = Validadores.validarObservacion(texto))
    }

    // ---------- GPS ----------

    /** La pantalla llama a esto DESPUÉS de que el usuario concedió el permiso de ubicación. */
    fun obtenerUbicacion() {
        viewModelScope.launch {
            _uiState.update { it.copy(buscandoUbicacion = true, mensajeUbicacion = null) }
            when (val r = ubicacionHelper.obtenerUbicacionActual()) {
                is ResultadoUbicacion.Exito -> _uiState.update {
                    it.copy(
                        buscandoUbicacion = false,
                        latitud = r.latitud, longitud = r.longitud, precisionMetros = r.precisionMetros,
                        distanciaAlPuntoMetros = calcularDistancia(r.latitud, r.longitud, it.puntoSeleccionado)
                    )
                }
                ResultadoUbicacion.SinPermiso -> onPermisoUbicacionDenegado()
                ResultadoUbicacion.GpsDesactivado -> _uiState.update {
                    it.copy(buscandoUbicacion = false, mensajeUbicacion = "El GPS está desactivado. Actívalo en los ajustes rápidos.")
                }
                ResultadoUbicacion.NoDisponible -> _uiState.update {
                    it.copy(buscandoUbicacion = false, mensajeUbicacion = "No se pudo obtener la ubicación. Intenta al aire libre.")
                }
            }
        }
    }

    fun onPermisoUbicacionDenegado() = _uiState.update {
        it.copy(buscandoUbicacion = false, mensajeUbicacion = "Sin permiso de ubicación: la medición se guardará sin coordenadas.")
    }

    fun quitarUbicacion() = _uiState.update {
        it.copy(latitud = null, longitud = null, precisionMetros = null, distanciaAlPuntoMetros = null, mensajeUbicacion = null)
    }

    private fun calcularDistancia(lat: Double?, lng: Double?, punto: PuntoMedicionEntity?): Float? =
        if (lat == null || lng == null || punto == null) null
        else ubicacionHelper.distanciaMetros(lat, lng, punto.latitud, punto.longitud)

    /** Limpia el formulario para registrar otra medición en el mismo punto. */
    fun nuevaMedicion() = _uiState.update {
        it.copy(valorTexto = "", observacion = "", valorError = null, observacionError = null, validarEnVivo = false, guardada = null)
    }

    // ---------- Guardar ----------

    fun guardar() {
        val s = _uiState.value
        val errorPunto = Validadores.validarPunto(s.puntoCodigo)
        val errorValor = Validadores.validarNivelCloro(s.valorTexto)
        val errorObservacion = Validadores.validarObservacion(s.observacion)

        if (errorPunto != null || errorValor != null || errorObservacion != null) {
            _uiState.update {
                it.copy(
                    puntoError = errorPunto, valorError = errorValor, observacionError = errorObservacion,
                    validarEnVivo = true, intentosFallidos = it.intentosFallidos + 1
                )
            }
            return
        }

        val usuario = authRepository.sesion.value ?: return
        val valor = Validadores.parsearDecimal(s.valorTexto) ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true) }
            val resultado = medicionRepository.registrarMedicionManual(
                puntoCodigo = s.puntoCodigo!!,
                valorPpm = valor,
                observacion = s.observacion,
                latitud = s.latitud,
                longitud = s.longitud,
                usuarioId = usuario.id,
                granjaIds = usuario.granjaIds
            )
            _uiState.update {
                it.copy(
                    guardando = false,
                    guardada = MedicionGuardada(
                        valorPpm = valor,
                        estado = resultado.medicion.estado,
                        tipo = ReglasCloro.tipoDesviacion(valor),
                        enviada = resultado.enviada
                    )
                )
            }
        }
    }
}
