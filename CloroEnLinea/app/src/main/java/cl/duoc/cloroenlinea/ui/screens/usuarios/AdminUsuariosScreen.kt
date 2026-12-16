@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package cl.duoc.cloroenlinea.ui.screens.usuarios

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.remote.dto.UsuarioDto
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.ui.AppViewModelProvider

/** Pestaña "Usuarios" del administrador: lista las cuentas de ms-usuarios y permite cambiar rol y estado. */
@Composable
fun AdminUsuariosScreen(
    viewModel: AdminUsuariosViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.mensajes.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Usuarios") },
                actions = {
                    IconButton(onClick = viewModel::cargar) { Icon(Icons.Filled.Refresh, contentDescription = "Actualizar usuarios") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                estado.cargando && estado.usuarios.isEmpty() ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                estado.error != null && estado.usuarios.isEmpty() -> SinDatos(estado.error!!, viewModel::cargar)
                else -> Lista(estado, viewModel)
            }
        }
    }
}

@Composable
private fun Lista(estado: AdminUsuariosUiState, viewModel: AdminUsuariosViewModel) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            // Filtro por rol con la cantidad de cuentas de cada uno
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = estado.filtroRol == null, onClick = { viewModel.filtrar(null) },
                    label = { Text("Todos (${estado.usuarios.size})") }
                )
                Rol.entries.forEach { rol ->
                    FilterChip(
                        selected = estado.filtroRol == rol, onClick = { viewModel.filtrar(rol) },
                        label = { Text("${rol.etiqueta} (${estado.cantidad(rol)})") }
                    )
                }
            }
        }
        items(estado.visibles, key = { it.id }) { u ->
            TarjetaUsuario(
                usuario = u,
                editable = estado.puedeEditar(u),
                edicion = estado.edicion?.takeIf { it.usuarioId == u.id },
                guardando = estado.guardando,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun TarjetaUsuario(
    usuario: UsuarioDto,
    editable: Boolean,
    edicion: EdicionUsuario?,
    guardando: Boolean,
    viewModel: AdminUsuariosViewModel
) {
    // ANIMACIÓN: el color del estado cambia suavemente al activar/desactivar
    val colorEstado by animateColorAsState(
        if (usuario.activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, label = "estadoUsuario"
    )
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).background(colorEstado, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        usuario.nombre.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""),
                        color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleSmall
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleSmall)
                    Text(usuario.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${usuario.rol.etiqueta} · " + if (usuario.activo) "Activo" else "Desactivado",
                        style = MaterialTheme.typography.labelMedium, color = colorEstado
                    )
                }
                if (editable && edicion == null) {
                    IconButton(
                        onClick = { viewModel.editar(usuario) },
                        modifier = Modifier.semantics { contentDescription = "Editar ${usuario.email}" }
                    ) { Icon(Icons.Filled.Edit, contentDescription = null) }
                } else if (!editable) {
                    Text("Tú", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            // ANIMACIÓN: el panel de edición se despliega dentro de la misma tarjeta
            AnimatedVisibility(
                visible = edicion != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                edicion?.let { e ->
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider()
                        Text("Rol", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Rol.entries.forEach { rol ->
                                FilterChip(selected = e.rol == rol, onClick = { viewModel.onRol(rol) }, label = { Text(rol.etiqueta) })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Cuenta activa", modifier = Modifier.weight(1f))
                            Switch(checked = e.activo, onCheckedChange = viewModel::onActivo)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = viewModel::cancelarEdicion, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                            Button(onClick = viewModel::guardarEdicion, enabled = !guardando, modifier = Modifier.weight(1f)) {
                                if (guardando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Guardar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SinDatos(mensaje: String, onReintentar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(48.dp))
        Spacer(Modifier.size(8.dp))
        Text(mensaje, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onReintentar) { Text("Reintentar") }
    }
}
