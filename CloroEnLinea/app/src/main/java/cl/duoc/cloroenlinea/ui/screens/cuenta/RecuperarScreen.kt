@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.cuenta

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.MensajeError
import cl.duoc.cloroenlinea.ui.components.sacudir

/** Recuperación de contraseña en 3 pasos: correo → pregunta de seguridad → listo. */
@Composable
fun RecuperarScreen(
    onVolver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recuperar contraseña") },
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
            // Barra de avance: 1/3, 2/3, 3/3 según el paso
            LinearProgressIndicator(
                progress = { (estado.paso.ordinal + 1) / 3f },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))

            // ANIMACIÓN: cada paso entra con una transición
            AnimatedContent(targetState = estado.paso, label = "pasoRecuperacion") { paso ->
                when (paso) {
                    PasoRecuperacion.CORREO -> PasoCorreo(estado, viewModel)
                    PasoRecuperacion.RESPUESTA -> PasoRespuesta(estado, viewModel)
                    PasoRecuperacion.LISTO -> PasoListo(onVolver)
                }
            }
        }
    }
}

@Composable
private fun PasoCorreo(estado: RecuperarUiState, viewModel: RecuperarViewModel) {
    Column(Modifier.sacudir(estado.intentosFallidos), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Escribe el correo de tu cuenta y te mostraremos tu pregunta de seguridad.", style = MaterialTheme.typography.bodyMedium)
        CampoTextoValidado(
            valor = estado.email, onValorChange = viewModel::onEmail,
            etiqueta = "Correo electrónico", error = estado.emailError, icono = Icons.Filled.Email,
            placeholder = "nombre@cloro.cl",
            teclado = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        MensajeError(estado.errorGeneral)
        BotonCarga(texto = "Continuar", cargando = estado.cargando, onClick = viewModel::buscarPregunta)
    }
}

@Composable
private fun PasoRespuesta(estado: RecuperarUiState, viewModel: RecuperarViewModel) {
    Column(Modifier.sacudir(estado.intentosFallidos), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(estado.email, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(estado.pregunta, style = MaterialTheme.typography.titleMedium)
        CampoTextoValidado(
            valor = estado.respuesta, onValorChange = viewModel::onRespuesta,
            etiqueta = "Tu respuesta", error = estado.respuestaError, icono = Icons.Filled.QuestionAnswer
        )
        CampoTextoValidado(
            valor = estado.nuevaPassword, onValorChange = viewModel::onNuevaPassword,
            etiqueta = "Nueva contraseña", error = estado.passwordError, icono = Icons.Filled.Lock,
            ayuda = "Mínimo 6 caracteres, con letras y números",
            esPassword = true, mostrarPassword = estado.mostrarPassword,
            onAlternarPassword = viewModel::alternarMostrarPassword,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        CampoTextoValidado(
            valor = estado.confirmacion, onValorChange = viewModel::onConfirmacion,
            etiqueta = "Repetir nueva contraseña", error = estado.confirmacionError, icono = Icons.Filled.Key,
            esPassword = true, mostrarPassword = estado.mostrarPassword,
            onAlternarPassword = viewModel::alternarMostrarPassword,
            teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        MensajeError(estado.errorGeneral)
        BotonCarga(texto = "Cambiar contraseña", cargando = estado.cargando, onClick = viewModel::cambiarPassword)
        TextButton(onClick = viewModel::cambiarCorreo, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Usar otro correo")
        }
    }
}

@Composable
private fun PasoListo(onIrALogin: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.LockReset, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(8.dp))
                Text("Contraseña actualizada", style = MaterialTheme.typography.headlineSmall)
                Text("Ya puedes ingresar con tu nueva contraseña.", textAlign = TextAlign.Center)
            }
        }
        Button(onClick = onIrALogin, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Ir a iniciar sesión") }
    }
}

@Composable
private fun BotonCarga(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !cargando, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)) {
        AnimatedContent(targetState = cargando, label = "boton$texto") { c ->
            if (c) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text(texto)
        }
    }
}
