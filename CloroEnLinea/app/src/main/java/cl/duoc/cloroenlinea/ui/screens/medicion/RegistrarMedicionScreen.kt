@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.medicion

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import cl.duoc.cloroenlinea.nativo.abrirAjustesDeLaApp
import cl.duoc.cloroenlinea.nativo.tienePermiso
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.EstadoChip
import cl.duoc.cloroenlinea.ui.components.SelectorDesplegable
import cl.duoc.cloroenlinea.ui.components.iconoEstado
import cl.duoc.cloroenlinea.ui.components.sacudir
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.theme.colorContenedor
import cl.duoc.cloroenlinea.ui.util.Formatos
import java.util.Locale

@Composable
fun RegistrarMedicionScreen(
    onVolver: () -> Unit,
    viewModel: RegistrarMedicionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar medición") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        }
    ) { padding ->
        // ANIMACIÓN: al guardar, el formulario se reemplaza por la confirmación con escala
        AnimatedContent(
            targetState = estado.guardada,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
            modifier = Modifier.padding(padding).fillMaxSize(),
            label = "formularioOConfirmacion"
        ) { guardada ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                if (guardada == null) {
                    Formulario(estado, viewModel)
                } else {
                    Confirmacion(guardada, onVolver = onVolver, onOtra = viewModel::nuevaMedicion)
                }
            }
        }
    }
}

@Composable
private fun Formulario(estado: RegistrarMedicionUiState, viewModel: RegistrarMedicionViewModel) {
    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp)
    ) {
        Column(Modifier.sacudir(estado.intentosFallidos), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectorDesplegable(
                etiqueta = "Punto de medición",
                opciones = estado.puntos,
                seleccionada = estado.puntoSeleccionado,
                textoDe = { "${it.codigo} · ${it.galpon}" },
                onSeleccionar = viewModel::onPuntoSeleccionado,
                error = estado.puntoError,
                icono = Icons.Filled.Place
            )

            CampoTextoValidado(
                valor = estado.valorTexto,
                onValorChange = viewModel::onValorChange,
                etiqueta = "Nivel de cloro libre",
                error = estado.valorError,
                icono = Icons.Filled.Science,
                placeholder = "Ej: 3,50",
                sufijo = "ppm",
                ayuda = "Rango normal: 3,00 a 5,00 ppm · máximo 2 decimales",
                teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
            )

            // Retroalimentación inmediata: muestra el estado que tendrá el valor antes de guardar
            AnimatedVisibility(
                visible = estado.estadoPrevisto != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                estado.estadoPrevisto?.let { VistaPreviaEstado(it, estado.tipoPrevisto?.etiqueta) }
            }

            CampoTextoValidado(
                valor = estado.observacion,
                onValorChange = viewModel::onObservacionChange,
                etiqueta = "Observación (opcional)",
                error = estado.observacionError,
                icono = Icons.AutoMirrored.Filled.Notes,
                placeholder = "Ej: agua turbia en el extremo de la línea",
                lineasMinimas = 3,
                maxCaracteres = Validadores.MAX_OBSERVACION
            )

            SeccionUbicacion(estado, viewModel)
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = viewModel::guardar,
            enabled = !estado.guardando,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            AnimatedContent(targetState = estado.guardando, label = "botonGuardar") { guardando ->
                if (guardando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text("Guardar medición")
            }
        }
    }
}

@Composable
private fun VistaPreviaEstado(estadoCloro: EstadoCloro, detalle: String?) {
    Card(
        colors = CardDefaults.cardColors(containerColor = estadoCloro.colorContenedor(), contentColor = estadoCloro.color()),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(iconoEstado(estadoCloro), contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Este valor quedará como: ${estadoCloro.etiqueta}", style = MaterialTheme.typography.titleSmall)
                if (detalle != null) Text("$detalle · se generará una alerta", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * RECURSO NATIVO (GPS) con manejo de permisos:
 *  1) Si ya hay permiso → se obtiene la ubicación.
 *  2) Si no → se pide con el diálogo del sistema (RequestMultiplePermissions).
 *  3) Si el usuario lo niega → se informa y se ofrece abrir los ajustes de la app.
 */
@Composable
private fun SeccionUbicacion(estado: RegistrarMedicionUiState, viewModel: RegistrarMedicionViewModel) {
    val context = LocalContext.current
    var permisoNegado by rememberSaveable { mutableStateOf(false) }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado.values.any { it }) {
            permisoNegado = false
            viewModel.obtenerUbicacion()
        } else {
            permisoNegado = true
            viewModel.onPermisoUbicacionDenegado()
        }
    }

    fun solicitarUbicacion() {
        if (tienePermiso(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            tienePermiso(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        ) {
            viewModel.obtenerUbicacion()
        } else {
            lanzadorPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Ubicación de la medición", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (estado.tieneUbicacion) {
                    IconButton(onClick = viewModel::quitarUbicacion) { Icon(Icons.Filled.Close, contentDescription = "Quitar ubicación") }
                }
            }

            AnimatedContent(targetState = Triple(estado.buscandoUbicacion, estado.tieneUbicacion, estado.latitud), label = "gps") { (buscando, tiene, _) ->
                Column {
                    when {
                        buscando -> Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Obteniendo ubicación…")
                        }
                        tiene -> {
                            Text(
                                Formatos.coordenadas(estado.latitud!!, estado.longitud!!),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            estado.precisionMetros?.let {
                                Text("Precisión: ±${it.toInt()} m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            estado.distanciaAlPuntoMetros?.let { distancia ->
                                val lejos = distancia > 500
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                                    Icon(
                                        if (lejos) Icons.Filled.Warning else Icons.Filled.CheckCircle, contentDescription = null,
                                        tint = if (lejos) EstadoCloro.ADVERTENCIA.color() else EstadoCloro.NORMAL.color(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (lejos) "Estás a ${formatearDistancia(distancia)} del punto registrado"
                                        else "Estás junto al punto (${formatearDistancia(distancia)})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                        else -> {
                            Text(
                                "Opcional: guarda dónde se tomó la muestra para validar que fue en el punto.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = ::solicitarUbicacion) {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Agregar ubicación GPS")
                            }
                        }
                    }
                }
            }

            estado.mensajeUbicacion?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            if (permisoNegado) {
                TextButton(onClick = { abrirAjustesDeLaApp(context) }) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir ajustes de permisos")
                }
            }
        }
    }
}

private fun formatearDistancia(metros: Float): String =
    if (metros < 1000) "${metros.toInt()} m" else String.format(Locale.US, "%.1f km", metros / 1000)

@Composable
private fun Confirmacion(guardada: MedicionGuardada, onVolver: () -> Unit, onOtra: () -> Unit) {
    Column(
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        // ANIMACIÓN con resorte (spring): el ícono "rebota" al aparecer.
        // MutableTransitionState(false) → true hace que la animación corra al entrar a la pantalla.
        val aparecer = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = aparecer,
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        ) {
            Icon(
                iconoEstado(guardada.estado), contentDescription = null,
                tint = guardada.estado.color(), modifier = Modifier.size(88.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text("Medición guardada", style = MaterialTheme.typography.headlineSmall)
        Text(Formatos.ppm(guardada.valorPpm), style = MaterialTheme.typography.displaySmall, color = guardada.estado.color())
        Spacer(Modifier.height(8.dp))
        EstadoChip(guardada.estado)
        guardada.tipo?.let {
            Spacer(Modifier.height(4.dp))
            Text(it.etiqueta, color = guardada.estado.color())
        }
        Spacer(Modifier.height(20.dp))

        if (guardada.enviada) {
            AvisoConfirmacion(Icons.Filled.CloudDone, "Enviada a ms-monitoreo y guardada en el servidor.")
            if (guardada.generaAlerta) {
                Spacer(Modifier.height(8.dp))
                AvisoConfirmacion(Icons.Filled.NotificationsActive, "ms-alertas generó una alerta para el equipo responsable del punto.")
            }
        } else {
            AvisoConfirmacion(Icons.Filled.CloudOff, "Sin conexión: quedó guardada en el teléfono y se enviará en la próxima sincronización.")
            if (guardada.generaAlerta) {
                Spacer(Modifier.height(8.dp))
                AvisoConfirmacion(Icons.Filled.NotificationsActive, "La alerta se creará cuando la medición llegue al servidor.")
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) { Text("Volver") }
        TextButton(onClick = onOtra, modifier = Modifier.fillMaxWidth()) { Text("Registrar otra medición") }
    }
}

@Composable
private fun AvisoConfirmacion(icono: ImageVector, texto: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(texto, style = MaterialTheme.typography.bodySmall)
        }
    }
}
