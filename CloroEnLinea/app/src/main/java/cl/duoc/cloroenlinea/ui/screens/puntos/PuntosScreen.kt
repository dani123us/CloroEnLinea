@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package cl.duoc.cloroenlinea.ui.screens.puntos

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.local.consulta.PuntoResumen
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.nativo.tienePermiso
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.EstadoChip
import cl.duoc.cloroenlinea.ui.components.EstadoVacio
import cl.duoc.cloroenlinea.ui.components.IndicadorPulso
import cl.duoc.cloroenlinea.ui.components.iconoEstado
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.theme.colorContenedor
import cl.duoc.cloroenlinea.ui.util.Formatos

@Composable
fun PuntosScreen(
    onPuntoClick: (String) -> Unit,
    onRegistrarMedicion: () -> Unit,
    onAdministrarPuntos: () -> Unit,
    viewModel: PuntosViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.mensajes.collect { snackbar.showSnackbar(it) } }
    SolicitarPermisoNotificaciones()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Puntos de medición")
                        estado.usuario?.let {
                            Text(
                                "${it.nombre} · ${it.rol.etiqueta}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (estado.puedeAdministrar) {
                        IconButton(onClick = onAdministrarPuntos) {
                            Icon(Icons.Filled.EditLocationAlt, contentDescription = "Administrar puntos")
                        }
                    }
                    IconButton(onClick = { viewModel.sincronizar() }, enabled = !estado.sincronizando) {
                        IconoSincronizar(girando = estado.sincronizando)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (estado.usuario?.puedeRegistrarMediciones == true) {
                ExtendedFloatingActionButton(
                    onClick = onRegistrarMedicion,
                    // En el FAB extendido, el lector de pantalla usa la descripción del ícono
                    icon = { Icon(Icons.Filled.Add, contentDescription = "Registrar medición") },
                    text = { Text("Registrar medición") }
                )
            }
        }
    ) { padding ->
        // Deslizar hacia abajo = pedir lecturas nuevas a ms-monitoreo
        PullToRefreshBox(
            isRefreshing = estado.sincronizando,
            onRefresh = { viewModel.sincronizar() },
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "resumen") {
                    ResumenEstados(
                        normales = estado.cantidad(EstadoCloro.NORMAL),
                        advertencias = estado.cantidad(EstadoCloro.ADVERTENCIA),
                        criticos = estado.cantidad(EstadoCloro.CRITICO)
                    )
                }
                item(key = "pendientes") {
                    AnimatedVisibility(
                        visible = estado.pendientes > 0,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        AvisoPendientes(estado.pendientes)
                    }
                }
                if (estado.granjas.size > 1) {
                    item(key = "filtros") {
                        FiltroGranjas(
                            granjas = estado.granjas.map { it.id to it.nombre },
                            seleccionada = estado.filtroGranja,
                            onSeleccionar = viewModel::seleccionarGranja
                        )
                    }
                }

                if (!estado.cargando && estado.puntosFiltrados.isEmpty()) {
                    item(key = "vacio") {
                        EstadoVacio(Icons.Filled.WaterDrop, "Sin puntos asignados", "No tienes granjas asignadas")
                    }
                }

                estado.puntosFiltrados.groupBy { it.granjaNombre }.forEach { (granja, puntos) ->
                    stickyHeader(key = "granja-$granja") { EncabezadoGranja(granja) }
                    items(puntos, key = { it.punto.codigo }) { punto ->
                        TarjetaPunto(
                            punto = punto,
                            onClick = { onPuntoClick(punto.punto.codigo) },
                            modifier = Modifier.animateItem() // ANIMACIÓN al reordenar/filtrar
                        )
                    }
                }
            }
        }
    }
}

/** Pide el permiso de notificaciones una vez (solo existe desde Android 13). */
@Composable
private fun SolicitarPermisoNotificaciones() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var yaPedido by rememberSaveable { mutableStateOf(false) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (!yaPedido && !tienePermiso(context, Manifest.permission.POST_NOTIFICATIONS)) {
            yaPedido = true
            lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** ANIMACIÓN: el ícono gira mientras se sincroniza. */
@Composable
private fun IconoSincronizar(girando: Boolean) {
    val transicion = rememberInfiniteTransition(label = "sync")
    val angulo by transicion.animateFloat(
        initialValue = 0f, targetValue = -360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "anguloSync"
    )
    Icon(
        Icons.Filled.Sync, contentDescription = "Sincronizar",
        modifier = if (girando) Modifier.rotate(angulo) else Modifier
    )
}

@Composable
private fun ResumenEstados(normales: Int, advertencias: Int, criticos: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        ContadorEstado(EstadoCloro.NORMAL, normales, Modifier.weight(1f))
        ContadorEstado(EstadoCloro.ADVERTENCIA, advertencias, Modifier.weight(1f))
        ContadorEstado(EstadoCloro.CRITICO, criticos, Modifier.weight(1f))
    }
}

@Composable
private fun ContadorEstado(estadoCloro: EstadoCloro, cantidad: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = estadoCloro.colorContenedor(), contentColor = estadoCloro.color())
    ) {
        Column(Modifier.padding(12.dp)) {
            Icon(iconoEstado(estadoCloro), contentDescription = null, modifier = Modifier.size(20.dp))
            // ANIMACIÓN: el número sube/baja al cambiar
            AnimatedContent(
                targetState = cantidad,
                transitionSpec = {
                    if (targetState > initialState) slideInVertically { it } + fadeIn() togetherWith slideOutVertically { -it } + fadeOut()
                    else slideInVertically { -it } + fadeIn() togetherWith slideOutVertically { it } + fadeOut()
                },
                label = "contador${estadoCloro.name}"
            ) { n -> Text("$n", style = MaterialTheme.typography.headlineMedium) }
            Text(estadoCloro.etiqueta, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun AvisoPendientes(cantidad: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(
                "$cantidad medición(es) guardada(s) en el teléfono, pendiente(s) de enviar a ms-monitoreo. Desliza hacia abajo para enviarlas.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun FiltroGranjas(granjas: List<Pair<String, String>>, seleccionada: String?, onSeleccionar: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { FilterChip(selected = seleccionada == null, onClick = { onSeleccionar(null) }, label = { Text("Todas") }) }
        items(granjas) { (id, nombre) ->
            FilterChip(selected = seleccionada == id, onClick = { onSeleccionar(id) }, label = { Text(nombre) })
        }
    }
}

@Composable
private fun EncabezadoGranja(nombre: String) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Factory, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(nombre, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun TarjetaPunto(punto: PuntoResumen, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val estadoCloro = punto.ultimoEstado
    val colorFranja by animateColorAsState(
        estadoCloro?.color() ?: MaterialTheme.colorScheme.outline, tween(500), label = "franja"
    )

    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // Franja de color a la izquierda: el estado se ve de lejos (jerarquía visual)
            Box(Modifier.width(6.dp).fillMaxHeight().background(colorFranja))
            Row(
                Modifier.padding(14.dp).weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(punto.punto.codigo, style = MaterialTheme.typography.titleMedium)
                        if (punto.alertasAbiertas > 0 && estadoCloro == EstadoCloro.CRITICO) {
                            IndicadorPulso(EstadoCloro.CRITICO.color(), tamano = 8.dp)
                        }
                    }
                    Text(
                        "${punto.punto.galpon} · ${punto.punto.tipo.etiqueta}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        punto.ultimaFecha?.let { "Actualizado ${Formatos.haceCuanto(it)}" } ?: "Sin mediciones",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (punto.alertasAbiertas > 0) {
                        Text(
                            "${punto.alertasAbiertas} alerta abierta",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    // ANIMACIÓN: el valor cambia con un fundido cuando llega una lectura nueva
                    AnimatedContent(targetState = punto.ultimoValor, label = "valor${punto.punto.codigo}") { valor ->
                        Text(
                            valor?.let { Formatos.ppm(it) } ?: "—",
                            style = MaterialTheme.typography.titleLarge,
                            color = estadoCloro?.color() ?: MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    EstadoChip(estadoCloro)
                }
            }
        }
    }
}
