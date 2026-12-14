@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.resumen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.local.consulta.EstadisticaPunto
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.TituloSeccion
import cl.duoc.cloroenlinea.ui.screens.detalle.Periodo
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.theme.colorContenedor
import cl.duoc.cloroenlinea.ui.util.Formatos

@Composable
fun ResumenScreen(
    onPuntoClick: (String) -> Unit,
    viewModel: ResumenViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("Resumen de calidad del agua") }) }) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Indicadores actuales ----------
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Kpi("Puntos en rango", "${estado.porcentajeNormal} %", "${estado.cantidad(EstadoCloro.NORMAL)} de ${estado.totalPuntos}", EstadoCloro.NORMAL, Modifier.weight(1f))
                    Kpi("Alertas críticas", "${estado.criticasAbiertas}", "abiertas", EstadoCloro.CRITICO, Modifier.weight(1f))
                    Kpi("Advertencias", "${estado.advertenciasAbiertas}", "abiertas", EstadoCloro.ADVERTENCIA, Modifier.weight(1f))
                }
            }

            item {
                Column {
                    TituloSeccion("Período de análisis")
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

            estado.promedioGeneral?.let { promedio ->
                item {
                    val e = ReglasCloro.evaluar(promedio)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Promedio general de cloro libre", style = MaterialTheme.typography.labelLarge)
                                Text("${estado.estadisticas.sumOf { it.total }} lecturas en ${estado.periodo.etiqueta}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(Formatos.ppm(promedio), style = MaterialTheme.typography.headlineSmall, color = e.color())
                        }
                    }
                }
            }

            // ---------- Por granja ----------
            if (estado.porGranja.isNotEmpty()) {
                item { TituloSeccion("Por granja") }
                items(estado.porGranja, key = { "granja-${it.nombre}" }) { g ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(g.nombre, style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                DatoChico("Promedio", Formatos.decimal(g.promedio))
                                DatoChico("Mínimo", Formatos.decimal(g.minimo))
                                DatoChico("Máximo", Formatos.decimal(g.maximo))
                                DatoChico("Lecturas", "${g.lecturas}")
                            }
                        }
                    }
                }
            }

            // ---------- Comparación entre puntos ----------
            if (estado.estadisticas.isNotEmpty()) {
                item {
                    Column {
                        TituloSeccion("Comparación entre puntos (promedio)")
                        Text(
                            "La línea vertical marca el rango normal (3 a 5 ppm). Toca un punto para ver su historial.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item {
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(vertical = 8.dp)) {
                            estado.estadisticas.forEachIndexed { i, e ->
                                BarraPunto(e, onClick = { onPuntoClick(e.puntoCodigo) })
                                if (i < estado.estadisticas.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Kpi(titulo: String, valor: String, detalle: String, estadoCloro: EstadoCloro, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = estadoCloro.colorContenedor(), contentColor = estadoCloro.color())
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(valor, style = MaterialTheme.typography.headlineSmall)
            Text(titulo, style = MaterialTheme.typography.labelMedium)
            Text(detalle, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DatoChico(titulo: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, style = MaterialTheme.typography.titleSmall)
        Text(titulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Barra horizontal del promedio de un punto, escala 0 a 8 ppm.
 * ANIMACIÓN: la barra crece desde 0 hasta su valor (animateFloatAsState).
 */
@Composable
private fun BarraPunto(e: EstadisticaPunto, onClick: () -> Unit) {
    val escalaMax = 8.0
    val estadoPromedio = ReglasCloro.evaluar(e.promedio)
    var iniciado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { iniciado = true }
    val fraccion by animateFloatAsState(
        targetValue = if (iniciado) (e.promedio / escalaMax).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = tween(800),
        label = "barra${e.puntoCodigo}"
    )
    val colorBarra = estadoPromedio.color()
    val colorFondo = MaterialTheme.colorScheme.surfaceVariant
    val colorRango = MaterialTheme.colorScheme.outline
    val inicioRango = (ReglasCloro.RANGO_POR_DEFECTO.minNormal / escalaMax).toFloat()
    val finRango = (ReglasCloro.RANGO_POR_DEFECTO.maxNormal / escalaMax).toFloat()

    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(e.puntoCodigo, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(
                "${Formatos.ppm(e.promedio)} · mín ${Formatos.decimal(e.minimo)} · máx ${Formatos.decimal(e.maximo)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(colorFondo)
        ) {
            Box(Modifier.fillMaxWidth(fraccion).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(colorBarra))
            // Marcas del rango normal
            MarcaVertical(inicioRango, colorRango)
            MarcaVertical(finRango, colorRango)
        }
    }
}

@Composable
private fun MarcaVertical(posicion: Float, color: Color) {
    Row(Modifier.fillMaxSize()) {
        if (posicion > 0f) Spacer(Modifier.weight(posicion))
        Box(Modifier.width(2.dp).fillMaxHeight().background(color))
        if (posicion < 1f) Spacer(Modifier.weight(1f - posicion))
    }
}
