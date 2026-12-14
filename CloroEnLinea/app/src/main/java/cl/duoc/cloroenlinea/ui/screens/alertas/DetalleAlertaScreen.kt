@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.alertas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.validacion.Validadores
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.EstadoChip
import cl.duoc.cloroenlinea.ui.components.FilaDato
import cl.duoc.cloroenlinea.ui.components.FotoEvidencia
import cl.duoc.cloroenlinea.ui.components.MiniaturaFoto
import cl.duoc.cloroenlinea.ui.components.SelectorDesplegable
import cl.duoc.cloroenlinea.ui.components.TituloSeccion
import cl.duoc.cloroenlinea.ui.components.sacudir
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.theme.colorContenedor
import cl.duoc.cloroenlinea.ui.util.Formatos
import java.io.File

@Composable
fun DetalleAlertaScreen(
    onVolver: () -> Unit,
    onRegistrarVerificacion: (String) -> Unit,
    onVerPunto: (String) -> Unit,
    viewModel: DetalleAlertaViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.mensajes.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alerta #${viewModel.alertaId}") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        val item = estado.alerta
        if (estado.cargando || item == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val alerta = item.alerta

        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Encabezado ----------
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = alerta.gravedad.colorContenedor()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                alerta.tipo.etiqueta, style = MaterialTheme.typography.titleLarge,
                                color = alerta.gravedad.color(), modifier = Modifier.weight(1f)
                            )
                            EstadoChip(alerta.gravedad)
                        }
                        Text(Formatos.ppm(alerta.valorPpm), style = MaterialTheme.typography.headlineMedium, color = alerta.gravedad.color())
                        Spacer(Modifier.height(8.dp))
                        FilaDato(Icons.Filled.Place, "Punto", "${alerta.puntoCodigo} · ${item.galpon}")
                        FilaDato(Icons.Filled.Factory, "Granja", item.granjaNombre)
                        FilaDato(Icons.Filled.Schedule, "Detectada", Formatos.fechaHora(alerta.fechaCreacion))
                        FilaDato(
                            if (estado.abierta) Icons.Filled.Lock else Icons.Filled.TaskAlt,
                            "Estado",
                            if (estado.abierta) "Abierta hace ${Formatos.duracion(alerta.fechaCreacion, System.currentTimeMillis())}"
                            else "Cerrada"
                        )
                        TextButton(onClick = { onVerPunto(alerta.puntoCodigo) }) { Text("Ver historial del punto") }
                    }
                }
            }

            // ---------- Acción sugerida (diferenciada por tipo de desviación) ----------
            if (estado.abierta) {
                item {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp)) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Acción sugerida", style = MaterialTheme.typography.titleSmall)
                                Text(ReglasCloro.accionSugerida(alerta.tipo), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // ---------- Verificación ----------
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Medición de verificación", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        estado.ultimaMedicion?.let { m ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Última: ${Formatos.ppm(m.valorPpm)}", modifier = Modifier.weight(1f))
                                EstadoChip(m.estado)
                            }
                            Text(Formatos.haceCuanto(m.fechaHora), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (estado.abierta) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (estado.verificacionNormal) "El punto ya volvió al rango normal. La alerta se puede cerrar."
                                else "Para cerrar la alerta, la última medición del punto debe estar en rango normal.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (estado.puedeRegistrarAccion) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { onRegistrarVerificacion(alerta.puntoCodigo) }) {
                                    Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Registrar medición de verificación")
                                }
                            }
                        }
                    }
                }
            }

            // ---------- Información de cierre ----------
            if (alerta.estado == EstadoAlerta.CERRADA) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Cierre", style = MaterialTheme.typography.titleSmall)
                            FilaDato(Icons.Filled.Person, "Cerrada por", alerta.cerradaPorNombre ?: "—")
                            FilaDato(Icons.Filled.Schedule, "Fecha", alerta.fechaCierre?.let { Formatos.fechaHora(it) } ?: "—")
                            alerta.comentarioCierre?.let { Text("“$it”", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }

            // ---------- Acciones registradas (lista del CRUD) ----------
            item {
                Column {
                    TituloSeccion("Acciones correctivas (${estado.acciones.size})")
                    AnimatedVisibility(estado.cargandoAcciones) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
            }
            if (estado.acciones.isEmpty() && !estado.cargandoAcciones) {
                item {
                    Text(
                        "Aún no se registran acciones para esta alerta.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(estado.acciones, key = { it.id }) { accion ->
                TarjetaAccion(
                    accion = accion,
                    puedeModificar = estado.puedeModificar(accion),
                    onEditar = { viewModel.editarAccion(accion) },
                    onEliminar = { viewModel.pedirEliminar(accion) },
                    modifier = Modifier.animateItem()
                )
            }

            // ---------- Formulario crear / editar acción ----------
            if (estado.puedeRegistrarAccion) {
                item { FormularioNuevaAccion(estado.formulario, viewModel) }
            }

            // ---------- Botón de cierre (solo supervisor) ----------
            if (estado.puedeCerrar) {
                item {
                    Button(
                        onClick = viewModel::abrirDialogoCierre,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cerrar alerta")
                    }
                }
            }
        }

        if (estado.cierre.visible) DialogoCerrarAlerta(estado.cierre, viewModel)
        estado.accionAEliminar?.let { accion ->
            AlertDialog(
                onDismissRequest = viewModel::cancelarEliminar,
                icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                title = { Text("¿Eliminar acción?") },
                text = { Text("Se eliminará \"${accion.tipoAccion}\" de ms-alertas. Esta operación no se puede deshacer.") },
                confirmButton = { TextButton(onClick = viewModel::confirmarEliminar) { Text("Eliminar") } },
                dismissButton = { TextButton(onClick = viewModel::cancelarEliminar) { Text("Cancelar") } }
            )
        }
    }
}

@Composable
private fun TarjetaAccion(
    accion: AccionCorrectivaEntity,
    puedeModificar: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp)) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(accion.tipoAccion, style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(4.dp))
                Text(accion.descripcion, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${accion.usuarioNombre} · ${Formatos.fechaHora(accion.fechaHora)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (puedeModificar) {
                    Row {
                        TextButton(onClick = onEditar) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Editar")
                        }
                        TextButton(onClick = onEliminar, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Eliminar")
                        }
                    }
                }
            }
            accion.fotoPath?.takeIf { File(it).exists() }?.let {
                Spacer(Modifier.width(12.dp))
                MiniaturaFoto(it, tamanoDp = 72)
            }
        }
    }
}

@Composable
private fun FormularioNuevaAccion(form: FormularioAccion, viewModel: DetalleAlertaViewModel) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp).sacudir(form.intentosFallidos),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (form.esEdicion) "Editar acción correctiva" else "Registrar acción correctiva",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (form.esEdicion) TextButton(onClick = viewModel::cancelarEdicion) { Text("Cancelar") }
            }
            SelectorDesplegable(
                etiqueta = "Tipo de acción",
                opciones = ReglasCloro.TIPOS_ACCION,
                seleccionada = form.tipoAccion,
                textoDe = { it },
                onSeleccionar = viewModel::onTipoAccion,
                error = form.tipoError,
                icono = Icons.Filled.Build
            )
            CampoTextoValidado(
                valor = form.descripcion,
                onValorChange = viewModel::onDescripcion,
                etiqueta = "Descripción de lo realizado",
                error = form.descripcionError,
                icono = Icons.AutoMirrored.Filled.Notes,
                lineasMinimas = 3,
                maxCaracteres = Validadores.MAX_DESCRIPCION_ACCION,
                teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            FotoEvidencia(
                fotoPath = form.fotoPath,
                onFotoTomada = viewModel::onFotoTomada,
                onQuitarFoto = viewModel::quitarFoto,
                onError = viewModel::mostrarMensaje
            )
            Button(onClick = viewModel::guardarAccion, enabled = !form.guardando, modifier = Modifier.fillMaxWidth()) {
                AnimatedContent(targetState = form.guardando, label = "botonAccion") { guardando ->
                    if (guardando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(if (form.esEdicion) "Guardar cambios" else "Guardar acción")
                }
            }
        }
    }
}

@Composable
private fun DialogoCerrarAlerta(cierre: DialogoCierre, viewModel: DetalleAlertaViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cancelarCierre,
        icon = { Icon(Icons.Filled.TaskAlt, contentDescription = null) },
        title = { Text("Cerrar alerta") },
        text = {
            Column {
                Text(
                    "ms-alertas verificará que exista una acción correctiva y que la última medición esté en rango normal.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                CampoTextoValidado(
                    valor = cierre.comentario,
                    onValorChange = viewModel::onComentarioCierre,
                    etiqueta = "Comentario de cierre",
                    error = cierre.error,
                    lineasMinimas = 2
                )
                AnimatedVisibility(cierre.cerrando, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    CircularProgressIndicator(Modifier.padding(top = 8.dp).size(24.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::confirmarCierre, enabled = !cierre.cerrando) { Text("Cerrar alerta") }
        },
        dismissButton = {
            TextButton(onClick = viewModel::cancelarCierre) { Text("Cancelar") }
        }
    )
}
