@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.alertas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.local.consulta.AlertaConPunto
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.EstadoChip
import cl.duoc.cloroenlinea.ui.components.EstadoVacio
import cl.duoc.cloroenlinea.ui.components.IndicadorPulso
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.util.Formatos

@Composable
fun AlertasScreen(
    onAlertaClick: (Long) -> Unit,
    viewModel: AlertasViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.mensajes.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Alertas") }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                EstadoAlerta.entries.forEachIndexed { i, opcion ->
                    val cantidad = if (opcion == EstadoAlerta.ABIERTA) estado.abiertas.size else estado.cerradas.size
                    SegmentedButton(
                        selected = estado.pestana == opcion,
                        onClick = { viewModel.cambiarPestana(opcion) },
                        shape = SegmentedButtonDefaults.itemShape(i, EstadoAlerta.entries.size),
                        label = { Text("${opcion.etiqueta}s ($cantidad)") }
                    )
                }
            }

            // Deslizar hacia abajo = descargar alertas desde ms-alertas
            PullToRefreshBox(
                isRefreshing = estado.actualizando,
                onRefresh = viewModel::actualizar,
                modifier = Modifier.fillMaxSize()
            ) {
                // ANIMACIÓN: fundido al cambiar entre abiertas y cerradas
                AnimatedContent(
                    targetState = estado.pestana,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "pestanaAlertas"
                ) { pestana ->
                    val lista = if (pestana == EstadoAlerta.ABIERTA) estado.abiertas else estado.cerradas
                    if (!estado.cargando && lista.isEmpty()) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            EstadoVacio(
                                Icons.Filled.TaskAlt,
                                if (pestana == EstadoAlerta.ABIERTA) "Sin alertas abiertas" else "Sin alertas cerradas",
                                if (pestana == EstadoAlerta.ABIERTA) "Todos los puntos están dentro del rango" else "Aún no se ha cerrado ninguna alerta"
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(lista, key = { it.alerta.id }) { item ->
                                TarjetaAlerta(item, estado.ahora, onClick = { onAlertaClick(item.alerta.id) }, Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaAlerta(item: AlertaConPunto, ahora: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val alerta = item.alerta
    val colorGravedad = alerta.gravedad.color()
    val abierta = alerta.estado == EstadoAlerta.ABIERTA

    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(if (abierta) colorGravedad else MaterialTheme.colorScheme.outlineVariant))
            Column(Modifier.padding(14.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (alerta.tipo == TipoDesviacion.BAJO) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = null, tint = colorGravedad
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(alerta.tipo.etiqueta, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (abierta && alerta.gravedad == EstadoCloro.CRITICO) IndicadorPulso(colorGravedad, tamano = 8.dp)
                    EstadoChip(alerta.gravedad)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${alerta.puntoCodigo} · ${item.galpon} · ${item.granjaNombre}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Valor detectado: ${Formatos.ppm(alerta.valorPpm)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorGravedad
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (abierta) "Abierta hace ${Formatos.duracion(alerta.fechaCreacion, ahora)}"
                        else "Cerrada ${alerta.fechaCierre?.let { Formatos.fechaHora(it) } ?: ""} por ${alerta.cerradaPorNombre ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    // Pendiente hace más de 1 hora: se destaca (base para el escalamiento futuro)
                    if (abierta && ahora - alerta.fechaCreacion > 60 * 60 * 1000L) {
                        Badge(containerColor = MaterialTheme.colorScheme.error) { Text("+1 h sin cerrar") }
                    }
                }
            }
        }
    }
}
