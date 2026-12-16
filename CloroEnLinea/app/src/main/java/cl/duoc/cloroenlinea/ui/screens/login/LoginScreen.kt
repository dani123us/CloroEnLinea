package cl.duoc.cloroenlinea.ui.screens.login

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.sacudir

@Composable
fun LoginScreen(
    onLoginExitoso: () -> Unit,
    onCrearCuenta: () -> Unit,
    onRecuperarPassword: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current

    LaunchedEffect(estado.loginExitoso) { if (estado.loginExitoso) onLoginExitoso() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp) // en tablets el formulario no se estira (adaptabilidad)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.WaterDrop, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp)
            )
            Text("Cloro en Línea", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Ingresa con tu cuenta de la granja",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(28.dp))

            // El formulario completo se sacude cuando el intento falla
            Column(
                modifier = Modifier.sacudir(estado.intentosFallidos),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CampoTextoValidado(
                    valor = estado.email,
                    onValorChange = viewModel::onEmailChange,
                    etiqueta = "Correo electrónico",
                    error = estado.emailError,
                    icono = Icons.Filled.Email,
                    placeholder = "nombre@cloro.cl",
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    habilitado = !estado.cargando
                )
                CampoTextoValidado(
                    valor = estado.password,
                    onValorChange = viewModel::onPasswordChange,
                    etiqueta = "Contraseña",
                    error = estado.passwordError,
                    icono = Icons.Filled.Lock,
                    esPassword = true,
                    mostrarPassword = estado.mostrarPassword,
                    onAlternarPassword = viewModel::alternarMostrarPassword,
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    acciones = KeyboardActions(onDone = { foco.clearFocus(); viewModel.iniciarSesion() }),
                    habilitado = !estado.cargando
                )

                // ANIMACIÓN: el mensaje de credenciales inválidas se despliega/oculta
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
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(estado.errorGeneral ?: "")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { foco.clearFocus(); viewModel.iniciarSesion() },
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                // ANIMACIÓN: el texto del botón cambia a un indicador de carga
                AnimatedContent(targetState = estado.cargando, label = "botonLogin") { cargando ->
                    if (cargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else Text("Ingresar")
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onRecuperarPassword) { Text("¿Olvidaste tu contraseña?") }
                TextButton(onClick = onCrearCuenta) { Text("Crear cuenta") }
            }

            Spacer(Modifier.height(20.dp))
            CuentasDemo(onSeleccionar = viewModel::usarCuentaDemo)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CuentasDemo(onSeleccionar: (String) -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Usuarios de prueba", style = MaterialTheme.typography.titleSmall)
            Text(
                "Contraseña: Cloro123",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { onSeleccionar("operario@cloro.cl") }, label = { Text("Operario") })
                AssistChip(onClick = { onSeleccionar("supervisor@cloro.cl") }, label = { Text("Supervisor") })
                AssistChip(onClick = { onSeleccionar("jefatura@cloro.cl") }, label = { Text("Jefatura") })
                AssistChip(onClick = { onSeleccionar("admin@cloro.cl") }, label = { Text("Administrador") })
            }
        }
    }
}
