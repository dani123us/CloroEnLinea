package cl.duoc.cloroenlinea.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.cloroenlinea.ui.AppViewModelProvider
import cl.duoc.cloroenlinea.ui.screens.admin.AdminPuntosScreen
import cl.duoc.cloroenlinea.ui.screens.admin.FormularioPuntoScreen
import cl.duoc.cloroenlinea.ui.screens.alertas.AlertasScreen
import cl.duoc.cloroenlinea.ui.screens.alertas.DetalleAlertaScreen
import cl.duoc.cloroenlinea.ui.screens.detalle.DetallePuntoScreen
import cl.duoc.cloroenlinea.ui.screens.inicio.InicioScreen
import cl.duoc.cloroenlinea.ui.screens.cuenta.RecuperarScreen
import cl.duoc.cloroenlinea.ui.screens.cuenta.RegistroScreen
import cl.duoc.cloroenlinea.ui.screens.login.LoginScreen
import cl.duoc.cloroenlinea.ui.screens.usuarios.AdminUsuariosScreen
import cl.duoc.cloroenlinea.ui.screens.medicion.RegistrarMedicionScreen
import cl.duoc.cloroenlinea.ui.screens.perfil.PerfilScreen
import cl.duoc.cloroenlinea.ui.screens.puntos.PuntosScreen
import cl.duoc.cloroenlinea.ui.screens.resumen.ResumenScreen

private const val DURACION = 300

/**
 * Grafo de navegación de toda la app.
 * - Las pestañas (Puntos, Alertas, Resumen, Perfil) muestran la barra inferior.
 * - Las pantallas de detalle y formularios la ocultan.
 * ANIMACIONES: las pantallas nuevas entran deslizándose desde la derecha;
 * entre pestañas hay un fundido; la barra inferior aparece/desaparece deslizándose.
 */
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    navegacionViewModel: NavegacionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val sesion by navegacionViewModel.sesion.collectAsStateWithLifecycle()
    val alertasAbiertas by navegacionViewModel.alertasAbiertas.collectAsStateWithLifecycle()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val items = itemsSegunRol(sesion?.rol)
    val mostrarBarra = items.any { it.ruta == rutaActual }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = mostrarBarra,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                NavigationBar {
                    items.forEach { item ->
                        val seleccionado = rutaActual == item.ruta
                        NavigationBarItem(
                            selected = seleccionado,
                            onClick = { navegarAPestana(navController, item.ruta) },
                            icon = {
                                BadgedBox(badge = {
                                    if (item.ruta == Rutas.ALERTAS && alertasAbiertas > 0) {
                                        Badge { Text("$alertasAbiertas") }
                                    }
                                }) {
                                    Icon(if (seleccionado) item.iconoSeleccionado else item.icono, contentDescription = item.titulo)
                                }
                            },
                            label = { Text(item.titulo) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Rutas.INICIO,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            enterTransition = {
                slideIntoContainer(SlideDirection.Start, tween(DURACION)) { it / 3 } + fadeIn(tween(DURACION))
            },
            exitTransition = { fadeOut(tween(DURACION / 2)) },
            popEnterTransition = { fadeIn(tween(DURACION)) },
            popExitTransition = {
                slideOutOfContainer(SlideDirection.End, tween(DURACION)) { it / 3 } + fadeOut(tween(DURACION))
            }
        ) {
            composable(Rutas.INICIO, enterTransition = { fadeIn() }) {
                InicioScreen(onDestinoListo = { destino ->
                    navController.navigate(destino) { popUpTo(Rutas.INICIO) { inclusive = true } }
                })
            }
            composable(Rutas.LOGIN, enterTransition = { fadeIn(tween(DURACION)) }) {
                LoginScreen(
                    onLoginExitoso = {
                        navController.navigate(Rutas.PUNTOS) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    onCrearCuenta = { navController.navigate(Rutas.REGISTRO) },
                    onRecuperarPassword = { navController.navigate(Rutas.RECUPERAR) }
                )
            }
            composable(Rutas.REGISTRO) { RegistroScreen(onVolver = { navController.popBackStack() }) }
            composable(Rutas.RECUPERAR) { RecuperarScreen(onVolver = { navController.popBackStack() }) }

            // ---------- Pestañas ----------
            composable(Rutas.PUNTOS, enterTransition = { fadeIn(tween(DURACION)) }, exitTransition = { fadeOut(tween(DURACION / 2)) }) {
                PuntosScreen(
                    onPuntoClick = { navController.navigate(Rutas.detallePunto(it)) },
                    onRegistrarMedicion = { navController.navigate(Rutas.registrarMedicion()) },
                    onAdministrarPuntos = { navController.navigate(Rutas.ADMIN_PUNTOS) }
                )
            }
            composable(Rutas.ALERTAS, enterTransition = { fadeIn(tween(DURACION)) }, exitTransition = { fadeOut(tween(DURACION / 2)) }) {
                AlertasScreen(onAlertaClick = { navController.navigate(Rutas.detalleAlerta(it)) })
            }
            composable(Rutas.RESUMEN, enterTransition = { fadeIn(tween(DURACION)) }, exitTransition = { fadeOut(tween(DURACION / 2)) }) {
                ResumenScreen(onPuntoClick = { navController.navigate(Rutas.detallePunto(it)) })
            }
            composable(Rutas.ADMIN_USUARIOS, enterTransition = { fadeIn(tween(DURACION)) }, exitTransition = { fadeOut(tween(DURACION / 2)) }) {
                AdminUsuariosScreen()
            }
            composable(Rutas.PERFIL, enterTransition = { fadeIn(tween(DURACION)) }, exitTransition = { fadeOut(tween(DURACION / 2)) }) {
                PerfilScreen(onSesionCerrada = {
                    navController.navigate(Rutas.LOGIN) { popUpTo(navController.graph.id) { inclusive = true } }
                })
            }

            // ---------- Detalle y formularios ----------
            composable(
                Rutas.DETALLE_PUNTO,
                arguments = listOf(navArgument(Rutas.ARG_PUNTO) { type = NavType.StringType })
            ) {
                DetallePuntoScreen(
                    onVolver = { navController.popBackStack() },
                    onRegistrarMedicion = { navController.navigate(Rutas.registrarMedicion(it)) }
                )
            }
            composable(
                Rutas.REGISTRAR_MEDICION,
                arguments = listOf(navArgument(Rutas.ARG_PUNTO) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) {
                RegistrarMedicionScreen(onVolver = { navController.popBackStack() })
            }
            composable(
                Rutas.DETALLE_ALERTA,
                arguments = listOf(navArgument(Rutas.ARG_ALERTA) { type = NavType.LongType })
            ) {
                DetalleAlertaScreen(
                    onVolver = { navController.popBackStack() },
                    onRegistrarVerificacion = { navController.navigate(Rutas.registrarMedicion(it)) },
                    onVerPunto = { navController.navigate(Rutas.detallePunto(it)) }
                )
            }

            // ---------- CRUD de puntos ----------
            composable(Rutas.ADMIN_PUNTOS) {
                AdminPuntosScreen(
                    onVolver = { navController.popBackStack() },
                    onCrear = { navController.navigate(Rutas.formularioPunto()) },
                    onEditar = { navController.navigate(Rutas.formularioPunto(it)) }
                )
            }
            composable(
                Rutas.FORMULARIO_PUNTO,
                arguments = listOf(navArgument(Rutas.ARG_CODIGO_EDITAR) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) {
                FormularioPuntoScreen(onVolver = { navController.popBackStack() })
            }
        }
    }
}

/** Navegación estándar de barra inferior: no apila pestañas repetidas y recuerda su estado. */
private fun navegarAPestana(navController: NavHostController, ruta: String) {
    navController.navigate(ruta) {
        popUpTo(Rutas.PUNTOS) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
