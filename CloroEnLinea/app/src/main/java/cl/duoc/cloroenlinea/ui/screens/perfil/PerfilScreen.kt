@file:OptIn(ExperimentalMaterial3Api::class)

package cl.duoc.cloroenlinea.ui.screens.perfil

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.cloroenlinea.BuildConfig
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.nativo.abrirAjustesDeLaApp
import cl.duoc.cloroenlinea.nativo.tienePermiso
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.components.CampoTextoValidado
import cl.duoc.cloroenlinea.ui.components.TituloSeccion
import cl.duoc.cloroenlinea.ui.theme.color

private val sinFondo @Composable get() = ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
fun PerfilScreen(
    onSesionCerrada: () -> Unit,
    viewModel: PerfilViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarSalida by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.mensajes.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(estado.sesionCerrada) { if (estado.sesionCerrada) onSesionCerrada() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Perfil") }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            estado.usuario?.let { u ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                u.nombre.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""),
                                style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            AssistChip(onClick = {}, label = { Text(u.rol.etiqueta) })
                        }
                        IconButton(onClick = viewModel::abrirEdicion) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar perfil")
                        }
                    }
                }

                // Cada rol muestra sus propios privilegios (polimorfismo: u.perfil es una subclase de PerfilRol)
                TituloSeccion("Mi rol: ${u.rol.etiqueta}")
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(u.perfil.descripcion, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        u.perfil.privilegios().forEach { privilegio ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                Icon(
                                    Icons.Filled.CheckCircle, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(privilegio, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            TituloSeccion("Granjas asignadas")
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column {
                    estado.granjas.forEach { g ->
                        ListItem(
                            colors = sinFondo,
                            leadingContent = { Icon(Icons.Filled.Factory, contentDescription = null) },
                            headlineContent = { Text(g.nombre) },
                            supportingContent = { Text(g.comuna) }
                        )
                    }
                }
            }

            TituloSeccion("Sincronización")
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (estado.pendientes == 0) "Todas las mediciones están sincronizadas."
                        else "${estado.pendientes} medición(es) guardada(s) solo en este teléfono.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(onClick = viewModel::sincronizar, enabled = !estado.sincronizando) {
                        if (estado.sincronizando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sincronizar ahora")
                    }
                }
            }

            TituloSeccion("Servicios conectados")
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column {
                    ListItem(
                        colors = sinFondo,
                        leadingContent = { Icon(Icons.Filled.Dns, contentDescription = null) },
                        headlineContent = { Text("ms-monitoreo (propio)") },
                        supportingContent = { Text(BuildConfig.MS_MONITOREO_URL) }
                    )
                    ListItem(
                        colors = sinFondo,
                        leadingContent = { Icon(Icons.Filled.Dns, contentDescription = null) },
                        headlineContent = { Text("ms-alertas (propio)") },
                        supportingContent = { Text(BuildConfig.MS_ALERTAS_URL) }
                    )
                    ListItem(
                        colors = sinFondo,
                        leadingContent = { Icon(Icons.Filled.Dns, contentDescription = null) },
                        headlineContent = { Text("ms-usuarios (propio)") },
                        supportingContent = { Text(BuildConfig.MS_USUARIOS_URL) }
                    )
                    ListItem(
                        colors = sinFondo,
                        leadingContent = { Icon(Icons.Filled.Public, contentDescription = null) },
                        headlineContent = { Text("Open-Meteo (API externa)") },
                        supportingContent = { Text(BuildConfig.OPEN_METEO_URL) }
                    )
                }
            }

            TituloSeccion("Rangos de cloro libre")
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    FilaRango(EstadoCloro.NORMAL, "3,00 a 5,00 ppm")
                    FilaRango(EstadoCloro.ADVERTENCIA, "2,00 a 2,99 o 5,01 a 6,00 ppm")
                    FilaRango(EstadoCloro.CRITICO, "menor a 2,00 o mayor a 6,00 ppm")
                }
            }

            TituloSeccion("Permisos de la aplicación")
            TarjetaPermisos()

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { confirmarSalida = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }

    if (formulario.abierto) {
        DialogoEditarPerfil(
            formulario = formulario,
            email = estado.usuario?.email.orEmpty(),
            onNombreChange = viewModel::onNombreChange,
            onPasswordActualChange = viewModel::onPasswordActualChange,
            onPasswordNuevaChange = viewModel::onPasswordNuevaChange,
            onConfirmacionChange = viewModel::onConfirmacionChange,
            onAlternarPassword = viewModel::alternarPassword,
            onGuardar = viewModel::guardarPerfil,
            onCancelar = viewModel::cerrarEdicion
        )
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Cerrar sesión?") },
            text = {
                Text(
                    if (estado.pendientes > 0) "Tienes ${estado.pendientes} medición(es) sin sincronizar. Quedarán guardadas en el teléfono."
                    else "Tendrás que ingresar tu correo y contraseña nuevamente."
                )
            },
            confirmButton = { TextButton(onClick = { confirmarSalida = false; viewModel.cerrarSesion() }) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } }
        )
    }
}

/**
 * Formulario de modificación de perfil. Solo muestra los errores que calcula el ViewModel.
 * El correo no se edita porque es el usuario con el que se inicia sesión.
 */
@Composable
private fun DialogoEditarPerfil(
    formulario: FormularioPerfil,
    email: String,
    onNombreChange: (String) -> Unit,
    onPasswordActualChange: (String) -> Unit,
    onPasswordNuevaChange: (String) -> Unit,
    onConfirmacionChange: (String) -> Unit,
    onAlternarPassword: () -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit
) {
    val tecladoPassword = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
    AlertDialog(
        onDismissRequest = { if (!formulario.guardando) onCancelar() },
        title = { Text("Editar perfil") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampoTextoValidado(
                    valor = formulario.nombre,
                    onValorChange = onNombreChange,
                    etiqueta = "Nombre completo",
                    error = formulario.errorNombre,
                    icono = Icons.Filled.Person,
                    ayuda = "Correo: $email (no se puede cambiar)",
                    teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    habilitado = !formulario.guardando
                )
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text(
                    "Cambiar contraseña (opcional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CampoTextoValidado(
                    valor = formulario.passwordActual,
                    onValorChange = onPasswordActualChange,
                    etiqueta = "Contraseña actual",
                    error = formulario.errorPasswordActual,
                    icono = Icons.Filled.Lock,
                    teclado = tecladoPassword,
                    esPassword = true,
                    mostrarPassword = formulario.mostrarPassword,
                    onAlternarPassword = onAlternarPassword,
                    habilitado = !formulario.guardando
                )
                CampoTextoValidado(
                    valor = formulario.passwordNueva,
                    onValorChange = onPasswordNuevaChange,
                    etiqueta = "Contraseña nueva",
                    error = formulario.errorPasswordNueva,
                    icono = Icons.Filled.Lock,
                    ayuda = "Mínimo 6 caracteres",
                    teclado = tecladoPassword,
                    esPassword = true,
                    mostrarPassword = formulario.mostrarPassword,
                    onAlternarPassword = onAlternarPassword,
                    habilitado = !formulario.guardando
                )
                CampoTextoValidado(
                    valor = formulario.confirmacion,
                    onValorChange = onConfirmacionChange,
                    etiqueta = "Repetir contraseña nueva",
                    error = formulario.errorConfirmacion,
                    icono = Icons.Filled.Lock,
                    teclado = tecladoPassword.copy(imeAction = ImeAction.Done),
                    esPassword = true,
                    mostrarPassword = formulario.mostrarPassword,
                    onAlternarPassword = onAlternarPassword,
                    habilitado = !formulario.guardando
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onGuardar, enabled = !formulario.guardando) {
                if (formulario.guardando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !formulario.guardando) { Text("Cancelar") } }
    )
}

@Composable
private fun FilaRango(estado: EstadoCloro, texto: String) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(estado.color(), CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(estado.etiqueta, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(96.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Muestra el estado de cada permiso peligroso y permite pedirlo.
 * Se vuelve a revisar al volver a la pantalla (por si el usuario lo cambió en Ajustes).
 */
@Composable
private fun TarjetaPermisos() {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose { }
    }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { revision++ }

    val permisos = buildList {
        add(Triple(Icons.Filled.CameraAlt, "Cámara · fotos de evidencia", Manifest.permission.CAMERA))
        add(Triple(Icons.Filled.LocationOn, "Ubicación · GPS al medir", Manifest.permission.ACCESS_FINE_LOCATION))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Triple(Icons.Filled.Notifications, "Notificaciones · alertas", Manifest.permission.POST_NOTIFICATIONS))
        }
    }

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column {
            permisos.forEach { (icono, nombre, permiso) ->
                // "revision" se lee aquí para que el estado se recalcule cuando cambie
                val concedido = revision >= 0 && tienePermiso(context, permiso)
                FilaPermiso(icono, nombre, concedido, onSolicitar = { lanzador.launch(permiso) })
            }
            TextButton(onClick = { abrirAjustesDeLaApp(context) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                Icon(Icons.AutoMirrored.Filled.Rule, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Administrar en Ajustes")
            }
        }
    }
}

@Composable
private fun FilaPermiso(icono: ImageVector, nombre: String, concedido: Boolean, onSolicitar: () -> Unit) {
    ListItem(
        colors = sinFondo,
        leadingContent = { Icon(icono, contentDescription = null) },
        headlineContent = { Text(nombre) },
        supportingContent = { Text(if (concedido) "Concedido" else "No concedido") },
        trailingContent = {
            if (concedido) Icon(Icons.Filled.CheckCircle, contentDescription = "Concedido", tint = EstadoCloro.NORMAL.color())
            else TextButton(onClick = onSolicitar) {
                Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Permitir")
            }
        }
    )
}
