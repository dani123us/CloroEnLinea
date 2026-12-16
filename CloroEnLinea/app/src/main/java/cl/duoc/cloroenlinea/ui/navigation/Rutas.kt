package cl.duoc.cloroenlinea.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import cl.duoc.cloroenlinea.domain.model.PerfilRol
import cl.duoc.cloroenlinea.domain.model.Rol

/** Todas las rutas de navegación de la app en un solo lugar. */
object Rutas {
    const val INICIO = "inicio"
    const val LOGIN = "login"

    // Pestañas de la barra inferior
    const val PUNTOS = "puntos"
    const val ALERTAS = "alertas"
    const val RESUMEN = "resumen"
    const val PERFIL = "perfil"
    const val ADMIN_USUARIOS = "usuarios" // solo administrador

    // Pantallas públicas (sin sesión)
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"

    // Pantallas con parámetros
    const val ARG_PUNTO = "puntoCodigo"
    const val ARG_ALERTA = "alertaId"
    const val ARG_CODIGO_EDITAR = "codigo"
    const val DETALLE_PUNTO = "punto/{$ARG_PUNTO}"
    const val REGISTRAR_MEDICION = "medicion/nueva?$ARG_PUNTO={$ARG_PUNTO}"
    const val DETALLE_ALERTA = "alerta/{$ARG_ALERTA}"

    // CRUD de puntos (supervisor y jefatura)
    const val ADMIN_PUNTOS = "admin/puntos"
    const val FORMULARIO_PUNTO = "admin/puntos/formulario?$ARG_CODIGO_EDITAR={$ARG_CODIGO_EDITAR}"

    fun detallePunto(codigo: String) = "punto/$codigo"
    fun registrarMedicion(codigo: String? = null) =
        if (codigo == null) "medicion/nueva" else "medicion/nueva?$ARG_PUNTO=$codigo"
    fun detalleAlerta(id: Long) = "alerta/$id"
    /** Sin código = crear punto nuevo; con código = editar ese punto. */
    fun formularioPunto(codigo: String? = null) =
        if (codigo == null) "admin/puntos/formulario" else "admin/puntos/formulario?$ARG_CODIGO_EDITAR=$codigo"
}

/** Ítem de la barra de navegación inferior. */
data class ItemBarra(
    val ruta: String,
    val titulo: String,
    val iconoSeleccionado: ImageVector,
    val icono: ImageVector
)

/** Cada rol ve pestañas distintas: el operario no ve "Resumen" (respuesta 14). */
fun itemsSegunRol(rol: Rol?): List<ItemBarra> = buildList {
    val perfil = rol?.let { PerfilRol.de(it) }
    add(ItemBarra(Rutas.PUNTOS, "Puntos", Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop))
    add(ItemBarra(Rutas.ALERTAS, "Alertas", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsActive))
    if (perfil?.veResumen == true) {
        add(ItemBarra(Rutas.RESUMEN, "Resumen", Icons.Filled.Assessment, Icons.Outlined.Assessment))
    }
    if (perfil?.puedeGestionarUsuarios == true) {
        add(ItemBarra(Rutas.ADMIN_USUARIOS, "Usuarios", Icons.Filled.ManageAccounts, Icons.Outlined.ManageAccounts))
    }
    add(ItemBarra(Rutas.PERFIL, "Perfil", Icons.Filled.Person, Icons.Outlined.Person))
}
