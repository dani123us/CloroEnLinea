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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.MensajeError
import cl.duoc.cloroenlinea.ui.components.SelectorDesplegable
import cl.duoc.cloroenlinea.ui.components.sacudir

/** Registro de usuario: formulario validado que crea la cuenta en ms-usuarios. */
@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Crear cuenta") },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                }
            )
        }
    ) { padding ->
        // ANIMACIÓN: al registrarse, el formulario se reemplaza por la confirmación
        AnimatedContent(targetState = estado.registrado, label = "registro", modifier = Modifier.padding(padding)) { listo ->
            if (listo) {
                CuentaCreada(nombre = estado.nombre.trim(), email = estado.email.trim(), onIrALogin = onVolver)
            } else {
                Formulario(estado, viewModel)
            }
        }
    }
}

@Composable
private fun Formulario(estado: RegistroUiState, viewModel: RegistroViewModel) {
    Column(
        Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp)
    ) {
        Text(
            "Las cuentas nuevas parten con el rol Operario. El administrador puede asignarte otro rol.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.sacudir(estado.intentosFallidos), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CampoTextoValidado(
                valor = estado.nombre, onValorChange = viewModel::onNombre,
                etiqueta = "Nombre completo", error = estado.nombreError, icono = Icons.Filled.Badge,
                placeholder = "Ej: Ana Pérez",
                teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            CampoTextoValidado(
                valor = estado.email, onValorChange = viewModel::onEmail,
                etiqueta = "Correo electrónico", error = estado.emailError, icono = Icons.Filled.Email,
                placeholder = "nombre@cloro.cl",
                teclado = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            SelectorDesplegable(
                etiqueta = "Granja donde trabajas",
                opciones = estado.granjas,
                seleccionada = estado.granja,
                textoDe = { "${it.id} · ${it.nombre}" },
                onSeleccionar = viewModel::onGranja,
                error = estado.granjaError,
                icono = Icons.Filled.Factory
            )
            CampoTextoValidado(
                valor = estado.password, onValorChange = viewModel::onPassword,
                etiqueta = "Contraseña", error = estado.passwordError, icono = Icons.Filled.Lock,
                ayuda = "Mínimo 6 caracteres, con letras y números",
                esPassword = true, mostrarPassword = estado.mostrarPassword,
                onAlternarPassword = viewModel::alternarMostrarPassword,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            CampoTextoValidado(
                valor = estado.confirmacion, onValorChange = viewModel::onConfirmacion,
                etiqueta = "Repetir contraseña", error = estado.confirmacionError, icono = Icons.Filled.Key,
                esPassword = true, mostrarPassword = estado.mostrarPassword,
                onAlternarPassword = viewModel::alternarMostrarPassword,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            SelectorDesplegable(
                etiqueta = "Pregunta de seguridad",
                opciones = RegistroViewModel.PREGUNTAS,
                seleccionada = estado.pregunta,
                textoDe = { it },
                onSeleccionar = viewModel::onPregunta,
                error = estado.preguntaError,
                icono = Icons.Filled.Shield
            )
            CampoTextoValidado(
                valor = estado.respuesta, onValorChange = viewModel::onRespuesta,
                etiqueta = "Respuesta", error = estado.respuestaError, icono = Icons.Filled.QuestionAnswer,
                ayuda = "La usarás si olvidas tu contraseña"
            )
            MensajeError(estado.errorGeneral)
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = viewModel::registrar,
            enabled = !estado.guardando,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            AnimatedContent(targetState = estado.guardando, label = "botonRegistro") { guardando ->
                if (guardando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text("Crear cuenta")
            }
        }
    }
}

@Composable
private fun CuentaCreada(nombre: String, email: String, onIrALogin: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.CheckCircle, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text("¡Cuenta creada!", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Bienvenido/a, $nombre. Ya puedes ingresar con $email.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        Button(onClick = onIrALogin, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Ir a iniciar sesión") }
    }
}
