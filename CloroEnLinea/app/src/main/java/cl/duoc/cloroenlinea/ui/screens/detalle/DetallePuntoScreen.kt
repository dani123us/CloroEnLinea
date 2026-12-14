@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.detalle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.EstadoChip
import cl.duoc.cloroenlinea.ui.components.FilaDato
import cl.duoc.cloroenlinea.ui.components.GraficoHistorial
import cl.duoc.cloroenlinea.ui.components.TituloSeccion
import cl.duoc.cloroenlinea.ui.components.iconoEstado
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.theme.colorContenedor
import cl.duoc.cloroenlinea.ui.util.Formatos

@Composable
fun DetallePuntoScreen(
    onVolver: () -> Unit,
    onRegistrarMedicion: (String) -> Unit,
    viewModel: DetallePuntoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(viewModel.puntoCodigo)
                        estado.punto?.let {
                            Text(it.granjaNombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        },
        floatingActionButton = {
            if (estado.puedeRegistrar) {
                ExtendedFloatingActionButton(
                    onClick = { onRegistrarMedicion(viewModel.puntoCodigo) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = "Nueva medición") },
                    text = { Text("Nueva medición") }
                )
            }
        }
    ) { padding ->
        val punto = estado.punto
        if (estado.cargando || punto == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { TarjetaValorActual(punto) }
            item { TarjetaClima(estado.clima, onReintentar = viewModel::cargarClima) }
            item { TarjetaDatosPunto(punto) }
            item {
                Column {
                    TituloSeccion("Historial")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        Periodo.entries.forEachIndexed { i, p ->
                            SegmentedButton(
                                selected = estado.periodo == p,
                                onClick = { viewModel.cambiarPeriodo(p) },
                                shape = SegmentedButtonDefaults.itemShape(i, Periodo.entries.size),
                                label = { Text(p.etiqueta) }
                            )
                        }
                    }
                }
            }
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        GraficoHistorial(estado.historial)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Banda verde: rango normal (3,00 – 5,00 ppm). Banda amarilla: advertencia.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            estado.estadisticas?.let { e ->
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Indicador("Promedio", Formatos.decimal(e.promedio), Modifier.weight(1f))
                        Indicador("Mínimo", Formatos.decimal(e.minimo), Modifier.weight(1f))
                        Indicador("Máximo", Formatos.decimal(e.maximo), Modifier.weight(1f))
                        Indicador("Lecturas", "${e.total}", Modifier.weight(1f))
                    }
                }
            }
            item { TituloSeccion("Últimas mediciones") }
            items(estado.ultimas, key = { it.id }) { medicion ->
                FilaMedicion(medicion, Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun TarjetaValorActual(punto: PuntoResumen) {
    val estadoCloro = punto.ultimoEstado
    val fondo by animateColorAsState(
        estadoCloro?.colorContenedor() ?: MaterialTheme.colorScheme.surfaceVariant, tween(600), label = "fondoValor"
    )
    Card(colors = CardDefaults.cardColors(containerColor = fondo), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Cloro libre actual", style = MaterialTheme.typography.labelLarge)
            // ANIMACIÓN: el valor grande entra con escala y fundido cuando cambia
            AnimatedContent(
                targetState = punto.ultimoValor,
                transitionSpec = { (scaleIn(initialScale = 0.8f) + fadeIn()) togetherWith fadeOut() },
                label = "valorActual"
            ) { valor ->
                Text(
                    valor?.let { Formatos.ppm(it) } ?: "Sin datos",
                    style = MaterialTheme.typography.displaySmall,
                    color = estadoCloro?.color() ?: MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            EstadoChip(estadoCloro)
            punto.ultimoValor?.let { valor ->
                ReglasCloro.tipoDesviacion(valor)?.let { tipo ->
                    Spacer(Modifier.height(6.dp))
                    Text(tipo.etiqueta, style = MaterialTheme.typography.bodyMedium, color = estadoCloro?.color() ?: MaterialTheme.colorScheme.onSurface)
                }
            }
            punto.ultimaFecha?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    "${Formatos.fechaHora(it)} (${Formatos.haceCuanto(it)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TarjetaDatosPunto(punto: PuntoResumen) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            FilaDato(Icons.Filled.Factory, "Galpón", punto.punto.galpon)
            FilaDato(Icons.Filled.Place, "Tipo de punto", punto.punto.tipo.etiqueta)
            FilaDato(Icons.Filled.Straighten, "Ubicación", punto.punto.ubicacion)
            FilaDato(Icons.Filled.LocationOn, "Coordenadas", Formatos.coordenadas(punto.punto.latitud, punto.punto.longitud))
        }
    }
}

@Composable
private fun Indicador(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor, style = MaterialTheme.typography.titleMedium)
            Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FilaMedicion(medicion: MedicionEntity, modifier: Modifier = Modifier) {
    ListItem(
        modifier = modifier,
        leadingContent = {
            Icon(iconoEstado(medicion.estado), contentDescription = medicion.estado.etiqueta, tint = medicion.estado.color())
        },
        headlineContent = { Text(Formatos.ppm(medicion.valorPpm), style = MaterialTheme.typography.titleSmall) },
        supportingContent = {
            Column {
                Text("${Formatos.fechaHora(medicion.fechaHora)} · ${medicion.origen.etiqueta}")
                medicion.observacion?.let { Text("“$it”", style = MaterialTheme.typography.bodySmall) }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (medicion.origen == OrigenMedicion.MANUAL) {
                    Icon(Icons.Filled.EditNote, contentDescription = "Manual", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    if (medicion.sincronizada) Icons.Filled.Cloud else Icons.Filled.CloudOff,
                    contentDescription = if (medicion.sincronizada) "Sincronizada" else "Pendiente de sincronizar",
                    modifier = Modifier.size(18.dp),
                    tint = if (medicion.sincronizada) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                )
            }
        }
    )
}
