@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.admin

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.domain.model.TipoPunto
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.SelectorDesplegable
import cl.duoc.cloroenlinea.ui.components.sacudir

/** Formulario validado para crear o editar un punto de medición (se guarda en ms-monitoreo). */
@Composable
fun FormularioPuntoScreen(
    onVolver: () -> Unit,
    viewModel: FormularioPuntoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(estado.guardado) { if (estado.guardado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (estado.esEdicion) "Editar ${estado.codigo}" else "Nuevo punto de medición") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp)
        ) {
            Column(Modifier.sacudir(estado.intentosFallidos), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SelectorDesplegable(
                    etiqueta = "Granja",
                    opciones = estado.granjas,
                    seleccionada = estado.granjaSeleccionada,
                    textoDe = { "${it.id} · ${it.nombre}" },
                    onSeleccionar = viewModel::onGranja,
                    error = estado.granjaError,
                    icono = Icons.Filled.Factory,
                    habilitado = !estado.esEdicion
                )
                CampoTextoValidado(
                    valor = estado.codigo,
                    onValorChange = viewModel::onCodigo,
                    etiqueta = "Código del punto",
                    error = estado.codigoError,
                    icono = Icons.Filled.Pin,
                    placeholder = "Ej: G1-BB-04",
                    ayuda = if (estado.esEdicion) "El código no se puede modificar" else "Granja-Tipo-Número (TQ, LD, BB)",
                    teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    habilitado = !estado.esEdicion
                )
                CampoTextoValidado(
                    valor = estado.galpon,
                    onValorChange = viewModel::onGalpon,
                    etiqueta = "Galpón",
                    error = estado.galponError,
                    icono = Icons.Filled.Home,
                    placeholder = "Ej: Galpón 4"
                )
                SelectorDesplegable(
                    etiqueta = "Tipo de punto",
                    opciones = TipoPunto.entries,
                    seleccionada = estado.tipo,
                    textoDe = { it.etiqueta },
                    onSeleccionar = viewModel::onTipo,
                    error = estado.tipoError,
                    icono = Icons.Filled.Category
                )
                CampoTextoValidado(
                    valor = estado.ubicacion,
                    onValorChange = viewModel::onUbicacion,
                    etiqueta = "Ubicación",
                    error = estado.ubicacionError,
                    icono = Icons.Filled.Straighten,
                    placeholder = "Ej: Extremo de la línea de bebederos"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoTextoValidado(
                        valor = estado.latitud,
                        onValorChange = viewModel::onLatitud,
                        etiqueta = "Latitud",
                        error = estado.latitudError,
                        icono = Icons.Filled.Place,
                        placeholder = "-33.6891",
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.weight(1f)
                    )
                    CampoTextoValidado(
                        valor = estado.longitud,
                        onValorChange = viewModel::onLongitud,
                        etiqueta = "Longitud",
                        error = estado.longitudError,
                        placeholder = "-71.2153",
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Error que devolvió el microservicio (ej: código repetido → 409)
                AnimatedVisibility(
                    visible = estado.errorGeneral != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(estado.errorGeneral ?: "")
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = viewModel::guardar,
                enabled = !estado.guardando,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                AnimatedContent(targetState = estado.guardando, label = "botonPunto") { guardando ->
                    if (guardando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text(if (estado.esEdicion) "Guardar cambios" else "Crear punto")
                }
            }
        }
    }
}
