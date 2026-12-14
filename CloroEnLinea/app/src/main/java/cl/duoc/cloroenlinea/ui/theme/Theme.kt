package cl.duoc.cloroenlinea.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import cl.duoc.cloroenlinea.domain.model.EstadoCloro

private val EsquemaClaro = lightColorScheme(
    primary = AzulAgua,
    onPrimary = Color.White,
    primaryContainer = AzulAguaClaro,
    onPrimaryContainer = AzulAguaOscuro,
    secondary = GrisAzul,
    onSecondary = Color.White,
    secondaryContainer = GrisAzulContainer,
    onSecondaryContainer = Color(0xFF0C1D29),
    tertiary = VerdeAgua,
    onTertiary = Color.White,
    tertiaryContainer = VerdeAguaContainer,
    onTertiaryContainer = Color(0xFF00201B),
    background = FondoClaro,
    surface = FondoClaro
)

private val EsquemaOscuro = darkColorScheme(
    primary = AzulAguaDark,
    onPrimary = Color(0xFF003354),
    primaryContainer = AzulAguaContainerDark,
    onPrimaryContainer = AzulAguaClaro,
    secondary = GrisAzulDark,
    onSecondary = Color(0xFF22323F),
    secondaryContainer = GrisAzulContainerDark,
    onSecondaryContainer = GrisAzulContainer,
    tertiary = VerdeAguaDark,
    onTertiary = Color(0xFF003730),
    tertiaryContainer = VerdeAguaContainerDark,
    onTertiaryContainer = VerdeAguaContainer,
    background = FondoOscuro,
    surface = FondoOscuro
)

/**
 * Tema Material Design 3 de la app.
 * No se usa "dynamic color" (colores del fondo de pantalla) para que los colores
 * de estado y la identidad de la app sean iguales en todos los teléfonos.
 * Soporta modo oscuro automáticamente.
 */
@Composable
fun CloroEnLineaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        content = content
    )
}

/** Color principal de cada estado (texto, íconos, líneas). */
@Composable
fun EstadoCloro.color(): Color {
    val oscuro = isSystemInDarkTheme()
    return when (this) {
        EstadoCloro.NORMAL -> if (oscuro) EstadoNormalDark else EstadoNormal
        EstadoCloro.ADVERTENCIA -> if (oscuro) EstadoAdvertenciaDark else EstadoAdvertencia
        EstadoCloro.CRITICO -> if (oscuro) EstadoCriticoDark else EstadoCritico
    }
}

/** Color de fondo suave de cada estado (chips, tarjetas). */
@Composable
fun EstadoCloro.colorContenedor(): Color {
    val oscuro = isSystemInDarkTheme()
    return when (this) {
        EstadoCloro.NORMAL -> if (oscuro) EstadoNormalContainerDark else EstadoNormalContainer
        EstadoCloro.ADVERTENCIA -> if (oscuro) EstadoAdvertenciaContainerDark else EstadoAdvertenciaContainer
        EstadoCloro.CRITICO -> if (oscuro) EstadoCriticoContainerDark else EstadoCriticoContainer
    }
}
