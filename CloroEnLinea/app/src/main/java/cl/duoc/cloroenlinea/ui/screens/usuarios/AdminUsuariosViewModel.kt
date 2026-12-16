package cl.duoc.cloroenlinea.ui.screens.usuarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.dto.UsuarioDto
import cl.duoc.cloroenlinea.data.remote.mensajeParaUsuario
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.UsuarioRepository
import cl.duoc.cloroenlinea.domain.model.Rol
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Cambios que el administrador está preparando para un usuario (se editan en la misma tarjeta). */
data class EdicionUsuario(val usuarioId: Long, val rol: Rol, val activo: Boolean)

data class AdminUsuariosUiState(
    val usuarios: List<UsuarioDto> = emptyList(),
    val filtroRol: Rol? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val edicion: EdicionUsuario? = null,
    val guardando: Boolean = false,
    val miId: Long? = null
) {
    val visibles: List<UsuarioDto> get() = usuarios.filter { filtroRol == null || it.rol == filtroRol }
    fun cantidad(rol: Rol) = usuarios.count { it.rol == rol }
    /** El administrador no puede cambiarse el rol a sí mismo (también lo valida el servidor). */
    fun puedeEditar(u: UsuarioDto) = u.id != miId
}

/** Gestión de usuarios (solo ADMINISTRADOR): listar, cambiar rol y activar/desactivar cuentas. */
class AdminUsuariosViewModel(
    private val authRepository: AuthRepository,
    private val usuarioRepository: UsuarioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsuariosUiState(miId = authRepository.sesion.value?.id))
    val uiState: StateFlow<AdminUsuariosUiState> = _uiState.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    init {
        cargar()
    }

    fun cargar() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val r = usuarioRepository.listar()
            _uiState.update {
                when (r) {
                    is ResultadoApi.Exito -> it.copy(cargando = false, usuarios = r.datos)
                    else -> it.copy(cargando = false, error = r.mensajeParaUsuario())
                }
            }
        }
    }

    fun filtrar(rol: Rol?) = _uiState.update { it.copy(filtroRol = rol) }

    fun editar(u: UsuarioDto) = _uiState.update {
        if (!it.puedeEditar(u)) it else it.copy(edicion = EdicionUsuario(u.id, u.rol, u.activo))
    }

    fun onRol(rol: Rol) = _uiState.update { it.copy(edicion = it.edicion?.copy(rol = rol)) }
    fun onActivo(activo: Boolean) = _uiState.update { it.copy(edicion = it.edicion?.copy(activo = activo)) }
    fun cancelarEdicion() = _uiState.update { it.copy(edicion = null) }

    fun guardarEdicion() {
        val edicion = _uiState.value.edicion ?: return
        _uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val r = usuarioRepository.actualizar(edicion.usuarioId, edicion.rol, edicion.activo)
            if (r is ResultadoApi.Exito) {
                _uiState.update { s ->
                    s.copy(
                        guardando = false, edicion = null,
                        usuarios = s.usuarios.map { if (it.id == r.datos.id) r.datos else it }
                    )
                }
                _mensajes.send("${r.datos.nombre}: ${r.datos.rol.etiqueta}" + if (r.datos.activo) "" else " (desactivado)")
            } else {
                _uiState.update { it.copy(guardando = false) }
                _mensajes.send(r.mensajeParaUsuario() ?: "No se pudo guardar")
            }
        }
    }
}
