package cl.duoc.cloroenlinea.ui.screens.alertas

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.local.consulta.AlertaConPunto
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.ResultadoCierre
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import cl.duoc.cloroenlinea.ui.navigation.Rutas
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del formulario de acción correctiva (sirve para CREAR y para EDITAR). */
data class FormularioAccion(
    val editandoId: Long? = null,      // null = acción nueva; con valor = editando esa acción
    val tipoAccion: String? = null,
    val descripcion: String = "",
    val fotoPath: String? = null,
    val tipoError: String? = null,
    val descripcionError: String? = null,
    val guardando: Boolean = false,
    val intentosFallidos: Int = 0,
    val validarEnVivo: Boolean = false
) {
    val esEdicion: Boolean get() = editandoId != null
}

/** Estado del diálogo "Cerrar alerta". */
data class DialogoCierre(
    val visible: Boolean = false,
    val comentario: String = "",
    val error: String? = null,
    val cerrando: Boolean = false
)

/** Estado local de la pantalla (lo que no viene de Room). */
data class EstadoPantallaAlerta(
    val formulario: FormularioAccion = FormularioAccion(),
    val cierre: DialogoCierre = DialogoCierre(),
    val accionAEliminar: AccionCorrectivaEntity? = null,
    val cargandoAcciones: Boolean = false
)

data class DetalleAlertaUiState(
    val alerta: AlertaConPunto? = null,
    val acciones: List<AccionCorrectivaEntity> = emptyList(),
    val ultimaMedicion: MedicionEntity? = null,
    val usuario: UsuarioSesion? = null,
    val formulario: FormularioAccion = FormularioAccion(),
    val cierre: DialogoCierre = DialogoCierre(),
    val accionAEliminar: AccionCorrectivaEntity? = null,
    val cargandoAcciones: Boolean = false,
    val cargando: Boolean = true
) {
    val abierta: Boolean get() = alerta?.alerta?.estado == EstadoAlerta.ABIERTA
    val puedeRegistrarAccion: Boolean get() = abierta && usuario?.puedeRegistrarMediciones == true
    val puedeCerrar: Boolean get() = abierta && usuario?.puedeCerrarAlertas == true

    /** Editar/eliminar: el autor de la acción o un supervisor, mientras la alerta esté abierta. */
    fun puedeModificar(accion: AccionCorrectivaEntity): Boolean =
        puedeRegistrarAccion && (accion.usuarioId == usuario?.id || usuario?.rol == Rol.SUPERVISOR)

    /** ¿Hay una medición posterior a la alerta que ya volvió al rango normal? */
    val verificacionNormal: Boolean
        get() {
            val a = alerta?.alerta ?: return false
            val m = ultimaMedicion ?: return false
            return m.estado == EstadoCloro.NORMAL && m.fechaHora >= a.fechaCreacion
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleAlertaViewModel(
    savedStateHandle: SavedStateHandle,
    private val alertaRepository: AlertaRepository,
    medicionRepository: MedicionRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val alertaId: Long = checkNotNull(savedStateHandle[Rutas.ARG_ALERTA])

    private val estadoLocal = MutableStateFlow(EstadoPantallaAlerta())

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    private val alerta = alertaRepository.observarAlerta(alertaId)
    private val ultimaMedicion = alerta.flatMapLatest { a ->
        if (a == null) flowOf(null) else medicionRepository.observarUltimaMedicion(a.alerta.puntoCodigo)
    }

    val uiState: StateFlow<DetalleAlertaUiState> = combine(
        alerta,
        alertaRepository.observarAcciones(alertaId),
        ultimaMedicion,
        authRepository.sesion,
        estadoLocal
    ) { a, acciones, ultima, usuario, local ->
        DetalleAlertaUiState(
            alerta = a, acciones = acciones, ultimaMedicion = ultima, usuario = usuario,
            formulario = local.formulario, cierre = local.cierre, accionAEliminar = local.accionAEliminar,
            cargandoAcciones = local.cargandoAcciones, cargando = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleAlertaUiState())

    init {
        cargarAcciones()
    }

    /** GET de las acciones de esta alerta desde ms-alertas. */
    fun cargarAcciones() {
        viewModelScope.launch {
            estadoLocal.update { it.copy(cargandoAcciones = true) }
            val r = alertaRepository.cargarAcciones(alertaId)
            estadoLocal.update { it.copy(cargandoAcciones = false) }
            r.mensajeParaUsuario()?.let { _mensajes.send(it) }
        }
    }

    // ---------- Formulario de acción correctiva (crear / editar) ----------

    private fun actualizarFormulario(cambio: (FormularioAccion) -> FormularioAccion) =
        estadoLocal.update { it.copy(formulario = cambio(it.formulario)) }

    fun onTipoAccion(tipo: String) = actualizarFormulario { it.copy(tipoAccion = tipo, tipoError = null) }

    fun onDescripcion(texto: String) = actualizarFormulario {
        it.copy(descripcion = texto, descripcionError = if (it.validarEnVivo) Validadores.validarDescripcionAccion(texto) else null)
    }

    /** La cámara guardó la foto: se asocia al formulario. */
    fun onFotoTomada(ruta: String) = actualizarFormulario { it.copy(fotoPath = ruta) }

    fun quitarFoto() {
        val ruta = estadoLocal.value.formulario.fotoPath
        // Solo se borra el archivo si no pertenece a una acción ya guardada
        if (ruta != null && uiState.value.acciones.none { it.fotoPath == ruta }) File(ruta).delete()
        actualizarFormulario { it.copy(fotoPath = null) }
    }

    /** Carga los datos de una acción existente en el formulario para editarla. */
    fun editarAccion(accion: AccionCorrectivaEntity) = actualizarFormulario {
        FormularioAccion(editandoId = accion.id, tipoAccion = accion.tipoAccion, descripcion = accion.descripcion, fotoPath = accion.fotoPath)
    }

    fun cancelarEdicion() = actualizarFormulario { FormularioAccion() }

    fun mostrarMensaje(texto: String) {
        viewModelScope.launch { _mensajes.send(texto) }
    }

    fun guardarAccion() {
        val f = estadoLocal.value.formulario
        val errorTipo = Validadores.validarTipoAccion(f.tipoAccion)
        val errorDescripcion = Validadores.validarDescripcionAccion(f.descripcion)
        if (errorTipo != null || errorDescripcion != null) {
            actualizarFormulario {
                it.copy(tipoError = errorTipo, descripcionError = errorDescripcion, validarEnVivo = true, intentosFallidos = it.intentosFallidos + 1)
            }
            return
        }
        val usuario = authRepository.sesion.value ?: return
        viewModelScope.launch {
            actualizarFormulario { it.copy(guardando = true) }
            val existente = f.editandoId?.let { id -> uiState.value.acciones.firstOrNull { it.id == id } }
            val resultado = if (existente != null) {
                alertaRepository.editarAccion(existente, f.tipoAccion!!, f.descripcion, f.fotoPath)
            } else {
                alertaRepository.registrarAccion(alertaId, f.tipoAccion!!, f.descripcion, f.fotoPath, usuario)
            }
            if (resultado is ResultadoApi.Exito) {
                actualizarFormulario { FormularioAccion() } // limpia el formulario
                _mensajes.send(if (existente != null) "Acción correctiva actualizada" else "Acción correctiva registrada")
            } else {
                actualizarFormulario { it.copy(guardando = false, intentosFallidos = it.intentosFallidos + 1) }
                _mensajes.send(resultado.mensajeParaUsuario() ?: "No se pudo guardar")
            }
        }
    }

    // ---------- Eliminar acción ----------

    fun pedirEliminar(accion: AccionCorrectivaEntity) = estadoLocal.update { it.copy(accionAEliminar = accion) }

    fun cancelarEliminar() = estadoLocal.update { it.copy(accionAEliminar = null) }

    fun confirmarEliminar() {
        val accion = estadoLocal.value.accionAEliminar ?: return
        estadoLocal.update { it.copy(accionAEliminar = null) }
        viewModelScope.launch {
            val r = alertaRepository.eliminarAccion(accion.id)
            if (r is ResultadoApi.Exito && estadoLocal.value.formulario.editandoId == accion.id) cancelarEdicion()
            _mensajes.send(r.mensajeParaUsuario() ?: "Acción correctiva eliminada")
        }
    }

    // ---------- Cierre de alerta ----------

    private fun actualizarCierre(cambio: (DialogoCierre) -> DialogoCierre) =
        estadoLocal.update { it.copy(cierre = cambio(it.cierre)) }

    fun abrirDialogoCierre() = actualizarCierre { DialogoCierre(visible = true) }

    fun cancelarCierre() = actualizarCierre { DialogoCierre() }

    fun onComentarioCierre(texto: String) = actualizarCierre {
        it.copy(comentario = texto, error = if (it.error != null) Validadores.validarComentarioCierre(texto) else null)
    }

    fun confirmarCierre() {
        val c = estadoLocal.value.cierre
        val error = Validadores.validarComentarioCierre(c.comentario)
        if (error != null) {
            actualizarCierre { it.copy(error = error) }
            return
        }
        val usuario = authRepository.sesion.value ?: return
        viewModelScope.launch {
            actualizarCierre { it.copy(cerrando = true) }
            val mensaje = when (val r = alertaRepository.cerrarAlerta(alertaId, usuario, c.comentario)) {
                ResultadoCierre.Cerrada -> "Alerta cerrada correctamente"
                ResultadoCierre.SinPermiso -> "Solo un supervisor puede cerrar alertas"
                ResultadoCierre.SinConexion -> "Sin conexión con ms-alertas. Intenta nuevamente."
                is ResultadoCierre.Rechazada -> r.mensaje
            }
            actualizarCierre { DialogoCierre() }
            _mensajes.send(mensaje)
        }
    }
}
