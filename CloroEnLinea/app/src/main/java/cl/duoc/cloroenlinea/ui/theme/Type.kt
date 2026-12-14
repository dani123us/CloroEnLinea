package cl.duoc.cloroenlinea.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val base = Typography()

/**
 * Tipografía M3 con números grandes y en negrita para leer el nivel de cloro
 * de un vistazo en terreno (jerarquía visual: el valor es lo más importante).
 */
val Tipografia = base.copy(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
)
