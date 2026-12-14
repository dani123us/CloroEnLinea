package cl.duoc.cloroenlinea.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.theme.colorContenedor

/** Ícono asociado a cada estado: el estado no depende solo del color (accesibilidad). */
fun iconoEstado(estado: EstadoCloro?): ImageVector = when (estado) {
    EstadoCloro.NORMAL -> Icons.Filled.CheckCircle
    EstadoCloro.ADVERTENCIA -> Icons.Filled.Warning
    EstadoCloro.CRITICO -> Icons.Filled.Error
    null -> Icons.AutoMirrored.Filled.HelpOutline
}

/**
 * Etiqueta de estado (Normal / Advertencia / Crítico).
 * ANIMACIÓN: el color cambia suavemente (animateColorAsState) cuando llega una medición nueva.
 */
@Composable
fun EstadoChip(estado: EstadoCloro?, modifier: Modifier = Modifier) {
    val fondo by animateColorAsState(
        estado?.colorContenedor() ?: MaterialTheme.colorScheme.surfaceVariant, tween(500), label = "fondoEstado"
    )
    val contenido by animateColorAsState(
        estado?.color() ?: MaterialTheme.colorScheme.onSurfaceVariant, tween(500), label = "colorEstado"
    )
    Surface(shape = RoundedCornerShape(50), color = fondo, contentColor = contenido, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(iconoEstado(estado), contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(estado?.etiqueta ?: "Sin datos", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * ANIMACIÓN infinita: un punto que "late" para llamar la atención sobre algo crítico.
 * Usa rememberInfiniteTransition para escalar y desvanecer un círculo detrás del principal.
 */
@Composable
fun IndicadorPulso(color: Color, modifier: Modifier = Modifier, tamano: Dp = 10.dp) {
    val transicion = rememberInfiniteTransition(label = "pulso")
    val escala by transicion.animateFloat(
        initialValue = 1f, targetValue = 2.2f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Restart), label = "escalaPulso"
    )
    val alfa by transicion.animateFloat(
        initialValue = 0.6f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Restart), label = "alfaPulso"
    )
    Box(modifier.size(tamano * 2.4f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(tamano)
                .graphicsLayer { scaleX = escala; scaleY = escala; alpha = alfa }
                .background(color, CircleShape)
        )
        Box(Modifier.size(tamano).background(color, CircleShape))
    }
}
