@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.EstadoVacio

/** Lista de puntos con acciones de Editar y Eliminar, y botón para crear uno nuevo. */
@Composable
fun AdminPuntosScreen(
    onVolver: () -> Unit,
    onCrear: () -> Unit,
    onEditar: (String) -> Unit,
    viewModel: AdminPuntosViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.mensajes.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Administrar puntos") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(onClick = viewModel::refrescar, enabled = !estado.procesando) {
                        Icon(Icons.Filled.Sync, contentDescription = "Actualizar desde ms-monitoreo")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCrear,
                icon = { Icon(Icons.Filled.Add, contentDescription = "Nuevo punto") },
                text = { Text("Nuevo punto") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            AnimatedVisibility(estado.procesando) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (!estado.cargando && estado.puntos.isEmpty()) {
                EstadoVacio(Icons.Filled.LocationOff, "Sin puntos", "Crea el primer punto de medición")
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(estado.puntos, key = { it.punto.codigo }) { punto ->
                    FilaPuntoAdmin(
                        punto = punto,
                        onEditar = { onEditar(punto.punto.codigo) },
                        onEliminar = { viewModel.pedirEliminar(punto) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    estado.puntoAEliminar?.let { punto ->
        AlertDialog(
            onDismissRequest = viewModel::cancelarEliminar,
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("¿Eliminar ${punto.punto.codigo}?") },
            text = { Text("Se eliminará el punto y todas sus mediciones en ms-monitoreo. Esta operación no se puede deshacer.") },
            confirmButton = { TextButton(onClick = viewModel::confirmarEliminar) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = viewModel::cancelarEliminar) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FilaPuntoAdmin(punto: PuntoResumen, onEditar: () -> Unit, onEliminar: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(punto.punto.codigo, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${punto.granjaNombre} · ${punto.punto.galpon} · ${punto.punto.tipo.etiqueta}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar ${punto.punto.codigo}") }
            IconButton(onClick = onEliminar) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${punto.punto.codigo}", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
