package cl.duoc.cloroenlinea.ui.screens.admin

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.domain.model.TipoPunto
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioPuntoUiState(
    val esEdicion: Boolean = false,
    val granjas: List<GranjaEntity> = emptyList(),
    val codigo: String = "",
    val granjaId: String? = null,
    val galpon: String = "",
    val tipo: TipoPunto? = null,
    val ubicacion: String = "",
    val latitud: String = "",
    val longitud: String = "",
    // errores por campo (null = válido)
    val codigoError: String? = null,
    val granjaError: String? = null,
    val galponError: String? = null,
    val tipoError: String? = null,
    val ubicacionError: String? = null,
    val latitudError: String? = null,
    val longitudError: String? = null,
    // envío
    val errorGeneral: String? = null,
    val guardando: Boolean = false,
    val intentosFallidos: Int = 0,
    val guardado: Boolean = false
) {
    val granjaSeleccionada: GranjaEntity? get() = granjas.firstOrNull { it.id == granjaId }
}

/**
 * Formulario para CREAR (POST /api/puntos) o EDITAR (PUT /api/puntos/{codigo}) un punto.
 * Si la ruta trae "codigo" es edición: se cargan los datos y el código no se puede cambiar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FormularioPuntoViewModel(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val medicionRepository: MedicionRepository
) : ViewModel() {

    private val codigoEditar: String? = savedStateHandle.get<String>(Rutas.ARG_CODIGO_EDITAR)

    private val _uiState = MutableStateFlow(FormularioPuntoUiState(esEdicion = codigoEditar != null))
    val uiState: StateFlow<FormularioPuntoUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sesion.filterNotNull()
                .flatMapLatest { medicionRepository.observarGranjas(it.granjaIds) }
                .collect { granjas -> _uiState.update { it.copy(granjas = granjas) } }
        }
        if (codigoEditar != null) {
            viewModelScope.launch {
                medicionRepository.obtenerPunto(codigoEditar)?.let { p ->
                    _uiState.update {
                        it.copy(
                            codigo = p.codigo, granjaId = p.granjaId, galpon = p.galpon, tipo = p.tipo,
                            ubicacion = p.ubicacion, latitud = p.latitud.toString(), longitud = p.longitud.toString()
                        )
                    }
                }
            }
        }
    }

    fun onCodigo(texto: String) = _uiState.update { it.copy(codigo = texto.uppercase().trim(), codigoError = null, errorGeneral = null) }
    fun onGranja(granja: GranjaEntity) = _uiState.update { it.copy(granjaId = granja.id, granjaError = null, codigoError = null) }
    fun onGalpon(texto: String) = _uiState.update { it.copy(galpon = texto, galponError = null) }
    fun onTipo(tipo: TipoPunto) = _uiState.update { it.copy(tipo = tipo, tipoError = null) }
    fun onUbicacion(texto: String) = _uiState.update { it.copy(ubicacion = texto, ubicacionError = null) }
    fun onLatitud(texto: String) = _uiState.update { it.copy(latitud = texto, latitudError = null) }
    fun onLongitud(texto: String) = _uiState.update { it.copy(longitud = texto, longitudError = null) }

    /** Regla de negocio: el código debe empezar con el id de su granja (ej: G2-BB-05 → Granja G2). */
    private fun validarCodigoConGranja(s: FormularioPuntoUiState): String? =
        Validadores.validarCodigoPunto(s.codigo)
            ?: if (s.granjaId != null && !s.codigo.startsWith("${s.granjaId}-")) "Debe comenzar con ${s.granjaId}-" else null

    fun guardar() {
        val s = _uiState.value
        val errores = s.copy(
            codigoError = validarCodigoConGranja(s),
            granjaError = Validadores.validarSeleccion(s.granjaId, "la granja"),
            galponError = Validadores.validarObligatorio(s.galpon, "El galpón"),
            tipoError = Validadores.validarSeleccion(s.tipo, "el tipo de punto"),
            ubicacionError = Validadores.validarObligatorio(s.ubicacion, "La ubicación"),
            latitudError = Validadores.validarLatitud(s.latitud),
            longitudError = Validadores.validarLongitud(s.longitud)
        )
        val hayErrores = listOf(
            errores.codigoError, errores.granjaError, errores.galponError, errores.tipoError,
            errores.ubicacionError, errores.latitudError, errores.longitudError
        ).any { it != null }
        if (hayErrores) {
            _uiState.value = errores.copy(intentosFallidos = s.intentosFallidos + 1)
            return
        }

        val punto = PuntoMedicionEntity(
            codigo = s.codigo.trim(),
            granjaId = s.granjaId!!,
            galpon = s.galpon.trim(),
            tipo = s.tipo!!,
            ubicacion = s.ubicacion.trim(),
            latitud = Validadores.parsearDecimal(s.latitud)!!,
            longitud = Validadores.parsearDecimal(s.longitud)!!
        )
        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, errorGeneral = null) }
            val r = if (s.esEdicion) medicionRepository.actualizarPunto(punto) else medicionRepository.crearPunto(punto)
            _uiState.update {
                if (r is ResultadoApi.Exito) it.copy(guardando = false, guardado = true)
                else it.copy(guardando = false, errorGeneral = r.mensajeParaUsuario(), intentosFallidos = it.intentosFallidos + 1)
            }
        }
    }
}
